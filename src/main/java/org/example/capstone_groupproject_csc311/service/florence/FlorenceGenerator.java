package org.example.capstone_groupproject_csc311.service.florence;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Runs Florence-2 end to end: picture and question in, short text out.
 * The model is four ONNX files. The vision encoder turns the picture into 577 feature vectors, the
 * embedder turns the question's tokens into vectors, the text encoder reads both together, and the
 * decoder then writes the answer one token at a time, reusing its cached attention state each step.
 */
public class FlorenceGenerator implements AutoCloseable {
    public static final String CAPTION_PROMPT = "What does the image describe?";
    public static final String READ_TEXT_PROMPT = "What is the text in the image?";

    private static final int HIDDEN_SIZE = 768;
    private static final int HEADS = 12;
    private static final int HEAD_SIZE = 64;
    // A safety limit only; answers normally end by themselves. A detailed description can take about 100
    // tokens and a page of text several hundred. The decoder itself has room for 1024.
    private static final int MAX_NEW_TOKENS = 600;
    private static final int NO_REPEAT_NGRAM = 3;

    private final OrtEnvironment environment = OrtEnvironment.getEnvironment();
    private final OrtSession visionEncoder;
    private final OrtSession tokenEmbedder;
    private final OrtSession textEncoder;
    private final OrtSession decoder;
    private final BpeTokenizer tokenizer;

    public FlorenceGenerator(FlorenceModelFiles files) throws IOException {
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            visionEncoder = environment.createSession(files.pathOf(FlorenceModelFiles.VISION_ENCODER).toString(), options);
            tokenEmbedder = environment.createSession(files.pathOf(FlorenceModelFiles.TOKEN_EMBEDDER).toString(), options);
            textEncoder = environment.createSession(files.pathOf(FlorenceModelFiles.TEXT_ENCODER).toString(), options);
            decoder = environment.createSession(files.pathOf(FlorenceModelFiles.DECODER).toString(), options);
        } catch (OrtException exception) {
            throw new IOException("The Florence-2 model could not be loaded.", exception);
        }
        tokenizer = new BpeTokenizer(files.pathOf(FlorenceModelFiles.VOCABULARY), files.pathOf(FlorenceModelFiles.MERGES));
    }

    /** A float tensor copied out of ONNX Runtime so it can be fed back in on the next step. */
    private record Cached(float[] values, long[] shape) {
    }

    public synchronized String generate(float[] pixels, String prompt) throws IOException {
        try {
            Cached imageFeatures = vision(pixels);
            Cached promptEmbeddings = embed(tokenizer.encode(prompt));
            Cached joined = join(imageFeatures, promptEmbeddings);
            Cached encoded = encode(joined);
            return decode(encoded);
        } catch (OrtException exception) {
            throw new IOException("The Florence-2 model could not analyze this image.", exception);
        }
    }

    private Cached vision(float[] pixels) throws OrtException {
        long[] shape = {1, 3, FlorenceImagePreprocessor.SIZE, FlorenceImagePreprocessor.SIZE};
        try (OnnxTensor input = OnnxTensor.createTensor(environment, FloatBuffer.wrap(pixels), shape);
             OrtSession.Result result = visionEncoder.run(Map.of("pixel_values", input))) {
            return copy((OnnxTensor) result.get(0));
        }
    }

    private Cached embed(long[] tokenIds) throws OrtException {
        try (OnnxTensor input = OnnxTensor.createTensor(environment, LongBuffer.wrap(tokenIds), new long[]{1, tokenIds.length});
             OrtSession.Result result = tokenEmbedder.run(Map.of("input_ids", input))) {
            return copy((OnnxTensor) result.get(0));
        }
    }

    /** The picture's feature vectors come first, then the question's, as one sequence. */
    private Cached join(Cached image, Cached text) {
        float[] values = new float[image.values.length + text.values.length];
        System.arraycopy(image.values, 0, values, 0, image.values.length);
        System.arraycopy(text.values, 0, values, image.values.length, text.values.length);
        return new Cached(values, new long[]{1, values.length / HIDDEN_SIZE, HIDDEN_SIZE});
    }

    private Cached encode(Cached joined) throws OrtException {
        long length = joined.shape[1];
        long[] mask = new long[(int) length];
        java.util.Arrays.fill(mask, 1);
        try (OnnxTensor embeddings = tensor(joined);
             OnnxTensor attention = OnnxTensor.createTensor(environment, LongBuffer.wrap(mask), new long[]{1, length});
             OrtSession.Result result = textEncoder.run(Map.of("inputs_embeds", embeddings, "attention_mask", attention))) {
            return copy((OnnxTensor) result.get(0));
        }
    }

    /** Greedy decoding: at every step pick the most likely next token, never repeating a 3-token run. */
    private String decode(Cached encoded) throws OrtException {
        long encodedLength = encoded.shape[1];
        long[] encoderMask = new long[(int) encodedLength];
        java.util.Arrays.fill(encoderMask, 1);

        Map<String, Cached> past = new HashMap<>();
        for (String name : decoder.getInputNames()) {
            if (name.startsWith("past_key_values.")) {
                past.put(name, new Cached(new float[0], new long[]{1, HEADS, 0, HEAD_SIZE}));
            }
        }

        List<Integer> generated = new ArrayList<>();
        generated.add(BpeTokenizer.END);   // the decoder starts from </s>, then the model is forced to open with <s>
        int next = BpeTokenizer.END;
        for (int step = 0; step < MAX_NEW_TOKENS; step++) {
            boolean usingCache = step > 0;
            Cached tokenEmbedding = embed(new long[]{next});
            Map<String, OnnxTensor> inputs = new HashMap<>();
            List<OnnxTensor> toClose = new ArrayList<>();
            try {
                inputs.put("inputs_embeds", track(toClose, tensor(tokenEmbedding)));
                inputs.put("encoder_hidden_states", track(toClose, tensor(encoded)));
                inputs.put("encoder_attention_mask", track(toClose, OnnxTensor.createTensor(environment,
                        LongBuffer.wrap(encoderMask), new long[]{1, encodedLength})));
                inputs.put("use_cache_branch", track(toClose, OnnxTensor.createTensor(environment,
                        new boolean[]{usingCache})));
                for (Map.Entry<String, Cached> entry : past.entrySet()) {
                    inputs.put(entry.getKey(), track(toClose, tensor(entry.getValue())));
                }

                try (OrtSession.Result result = decoder.run(inputs)) {
                    next = step == 0 ? BpeTokenizer.START : pickNext(lastLogits(result), generated);
                    for (Map.Entry<String, Cached> entry : past.entrySet()) {
                        boolean encoderPart = entry.getKey().contains(".encoder.");
                        if (encoderPart && usingCache) {
                            continue;   // the encoder side never changes after the first step
                        }
                        String outputName = "present." + entry.getKey().substring("past_key_values.".length());
                        entry.setValue(copy((OnnxTensor) result.get(outputName).orElseThrow()));
                    }
                }
            } finally {
                toClose.forEach(OnnxTensor::close);
            }
            generated.add(next);
            if (next == BpeTokenizer.END) {
                break;
            }
        }
        return tokenizer.decode(generated);
    }

    private float[] lastLogits(OrtSession.Result result) throws OrtException {
        OnnxTensor logits = (OnnxTensor) result.get("logits").orElseThrow();
        long[] shape = logits.getInfo().getShape();
        int vocabulary = (int) shape[2];
        int length = (int) shape[1];
        float[] all = new float[length * vocabulary];
        logits.getFloatBuffer().get(all);
        float[] last = new float[vocabulary];
        System.arraycopy(all, (length - 1) * vocabulary, last, 0, vocabulary);
        return last;
    }

    private int pickNext(float[] logits, List<Integer> generated) {
        Set<Integer> banned = bannedByRepeat(generated);
        int best = -1;
        for (int token = 0; token < logits.length; token++) {
            if (banned.contains(token) || token == BpeTokenizer.PAD) {
                continue;
            }
            if (best < 0 || logits[token] > logits[best]) {
                best = token;
            }
        }
        return best;
    }

    /** Tokens that would complete a 3-token run that has already been written. */
    private Set<Integer> bannedByRepeat(List<Integer> generated) {
        Set<Integer> banned = new HashSet<>();
        int size = generated.size();
        if (size < NO_REPEAT_NGRAM) {
            return banned;
        }
        List<Integer> tail = generated.subList(size - (NO_REPEAT_NGRAM - 1), size);
        for (int i = 0; i + NO_REPEAT_NGRAM <= size; i++) {
            if (generated.subList(i, i + NO_REPEAT_NGRAM - 1).equals(tail)) {
                banned.add(generated.get(i + NO_REPEAT_NGRAM - 1));
            }
        }
        return banned;
    }

    private static OnnxTensor track(List<OnnxTensor> list, OnnxTensor tensor) {
        list.add(tensor);
        return tensor;
    }

    private OnnxTensor tensor(Cached cached) throws OrtException {
        return OnnxTensor.createTensor(environment, FloatBuffer.wrap(cached.values), cached.shape);
    }

    private static Cached copy(OnnxTensor tensor) throws OrtException {
        FloatBuffer buffer = tensor.getFloatBuffer();
        float[] values = new float[buffer.remaining()];
        buffer.get(values);
        return new Cached(values, tensor.getInfo().getShape());
    }

    @Override
    public synchronized void close() {
        for (OrtSession session : new OrtSession[]{visionEncoder, tokenEmbedder, textEncoder, decoder}) {
            try {
                session.close();
            } catch (OrtException exception) {
                throw new IllegalStateException("Could not release the Florence-2 model.", exception);
            }
        }
    }
}
