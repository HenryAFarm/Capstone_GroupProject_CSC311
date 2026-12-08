package org.example.capstone_groupproject_csc311.service.florence;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Consumer;

/**
 * Finds the Florence-2 model files on this computer and downloads any that are missing.
 * Every file is pinned to one Hugging Face revision and checked against a SHA-256 hash,
 * the same way LocalImageClassifier handles the MobileNet model.
 */
public class FlorenceModelFiles {
    // Florence-2-base, MIT licensed. Pinned so a later upload cannot change what we run.
    private static final String REVISION = "d59e079711c57174f29265539fb4cc9f0f335916";
    private static final String BASE_URL = "https://huggingface.co/onnx-community/Florence-2-base/resolve/" + REVISION + "/";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /** One downloadable file: where it lives in the repository, its hash, and its size for progress. */
    public record ModelFile(String name, String sha256, long bytes) {
    }

    public static final ModelFile VISION_ENCODER = new ModelFile("onnx/vision_encoder_quantized.onnx",
            "56351a93ecfb61a0384dc63c130cc5bdeea8de1a85f172e109821c7cc956be5a", 93_788_276L);
    public static final ModelFile TOKEN_EMBEDDER = new ModelFile("onnx/embed_tokens_quantized.onnx",
            "8818c58a214e53bf7e22c48bb4674c2fa3112b9539c3ce4075a2eac797b1ef74", 39_390_496L);
    public static final ModelFile TEXT_ENCODER = new ModelFile("onnx/encoder_model_quantized.onnx",
            "a0459867dc116e8e49f53073e368e45c21169d0b0dd7dc350abed06926e0d835", 43_651_493L);
    public static final ModelFile DECODER = new ModelFile("onnx/decoder_model_merged_quantized.onnx",
            "7ffecf4dd98784308878fd52a7f95ed64f5ed025b4785f6f105450be8fe2be04", 98_177_854L);
    public static final ModelFile VOCABULARY = new ModelFile("vocab.json",
            "ed19656ea1707df69134c4af35c8ceda2cc9860bf2c3495026153a133670ab5e", 798_293L);
    public static final ModelFile MERGES = new ModelFile("merges.txt",
            "1ce1664773c50f3e0cc8842619a93edc4624525b728b188a9e0be33b7726adc5", 456_318L);

    private static final List<ModelFile> ALL_FILES =
            List.of(VISION_ENCODER, TOKEN_EMBEDDER, TEXT_ENCODER, DECODER, VOCABULARY, MERGES);

    private final Path directory;

    public FlorenceModelFiles() {
        this(Path.of(System.getProperty("user.home"), ".image-describer", "models", "florence-2-base"));
    }

    public FlorenceModelFiles(Path directory) {
        this.directory = directory;
    }

    public Path pathOf(ModelFile file) {
        return directory.resolve(file.name().replace('/', '_'));
    }

    /** True when every file is already on disk with the right size. The hash is checked after a download. */
    public boolean isDownloaded() {
        return ALL_FILES.stream().allMatch(file -> {
            try {
                return Files.exists(pathOf(file)) && Files.size(pathOf(file)) == file.bytes();
            } catch (IOException exception) {
                return false;
            }
        });
    }

    /** Total size of everything that still has to be downloaded, in bytes. */
    public long bytesToDownload() {
        return ALL_FILES.stream().filter(file -> !Files.exists(pathOf(file))).mapToLong(ModelFile::bytes).sum();
    }

    /**
     * Downloads whatever is missing. The status callback gets short messages such as
     * "Downloading Florence-2 (2 of 6)" so the screen can show something while the first run waits.
     */
    public void ensureDownloaded(Consumer<String> status) throws IOException, InterruptedException {
        Files.createDirectories(directory);
        int position = 0;
        for (ModelFile file : ALL_FILES) {
            position++;
            Path target = pathOf(file);
            if (Files.exists(target) && Files.size(target) == file.bytes()) {
                continue;
            }
            if (status != null) {
                status.accept("Downloading the Florence-2 image model (" + position + " of " + ALL_FILES.size()
                        + "). This only happens once.");
            }
            download(BASE_URL + file.name(), target);
            if (!file.sha256().equals(sha256(target))) {
                Files.deleteIfExists(target);
                throw new IOException("The downloaded file " + file.name() + " failed its integrity check.");
            }
        }
    }

    private void download(String source, Path destination) throws IOException, InterruptedException {
        Path temporary = destination.resolveSibling(destination.getFileName() + ".part");
        HttpRequest request = HttpRequest.newBuilder(URI.create(source))
                .timeout(Duration.ofMinutes(10))
                .header("User-Agent", "ImageDescriber/1.0")
                .GET()
                .build();
        HttpResponse<Path> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofFile(temporary));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            Files.deleteIfExists(temporary);
            throw new IOException("Could not download the Florence-2 model (HTTP " + response.statusCode()
                    + "). Check your internet connection.");
        }
        Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
    }

    static String sha256(Path path) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (var input = Files.newInputStream(path)) {
                byte[] buffer = new byte[1 << 16];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    digest.update(buffer, 0, count);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available in this Java runtime.", exception);
        }
    }
}
