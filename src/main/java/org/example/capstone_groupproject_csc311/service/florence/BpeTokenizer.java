package org.example.capstone_groupproject_csc311.service.florence;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The byte-level BPE tokenizer Florence-2 uses (the same scheme as GPT-2 and BART).
 * Text is split into words, every byte of a word is shown as one printable character, and the most
 * frequently merged neighbouring pairs from merges.txt are joined until nothing more can be joined.
 */
public class BpeTokenizer {
    public static final int START = 0;      // <s>
    public static final int PAD = 1;        // <pad>
    public static final int END = 2;        // </s>
    private static final int UNKNOWN = 3;   // <unk>; ids 0 to 3 are never part of the text

    private static final Pattern WORDS = Pattern.compile(
            "'s|'t|'re|'ve|'m|'ll|'d| ?\\p{L}+| ?\\p{N}+| ?[^\\s\\p{L}\\p{N}]+|\\s+(?!\\S)|\\s+");
    private static final String[] BYTE_TO_CHAR = new String[256];
    private static final Map<Character, Integer> CHAR_TO_BYTE = new HashMap<>();

    static {
        // GPT-2's trick: printable bytes map to themselves, the rest are shifted to unused characters.
        int shifted = 0;
        for (int b = 0; b < 256; b++) {
            boolean printable = (b >= '!' && b <= '~') || (b >= 0xA1 && b <= 0xAC) || (b >= 0xAE && b <= 0xFF);
            char c = printable ? (char) b : (char) (256 + shifted++);
            BYTE_TO_CHAR[b] = String.valueOf(c);
            CHAR_TO_BYTE.put(c, b);
        }
    }

    private final Map<String, Integer> vocabulary;
    private final Map<Integer, String> tokenById = new HashMap<>();
    private final Map<String, Integer> mergeRank = new HashMap<>();

    public BpeTokenizer(Path vocabularyFile, Path mergesFile) throws IOException {
        vocabulary = new ObjectMapper().readValue(vocabularyFile.toFile(), new TypeReference<Map<String, Integer>>() {
        });
        vocabulary.forEach((token, id) -> tokenById.put(id, token));
        int rank = 0;
        for (String line : Files.readAllLines(mergesFile, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#version")) {
                continue;
            }
            mergeRank.put(line, rank++);
        }
        if (vocabulary.isEmpty() || mergeRank.isEmpty()) {
            throw new IOException("The tokenizer files for the local image model are empty.");
        }
    }

    /** Text to token ids, wrapped as &lt;s&gt; ... &lt;/s&gt; the way the model was trained. */
    public long[] encode(String text) {
        List<Long> ids = new ArrayList<>();
        ids.add((long) START);
        Matcher matcher = WORDS.matcher(text);
        while (matcher.find()) {
            StringBuilder mapped = new StringBuilder();
            for (byte b : matcher.group().getBytes(StandardCharsets.UTF_8)) {
                mapped.append(BYTE_TO_CHAR[b & 0xFF]);
            }
            for (String piece : merge(mapped.toString())) {
                Integer id = vocabulary.get(piece);
                if (id == null) {
                    throw new IllegalStateException("The tokenizer has no entry for \"" + piece + "\".");
                }
                ids.add((long) id);
            }
        }
        ids.add((long) END);
        return ids.stream().mapToLong(Long::longValue).toArray();
    }

    /**
     * Token ids back to text. Special tokens such as &lt;s&gt; and &lt;/s&gt; are left out. Ids that are not in
     * the vocabulary are the model's position markers, which follow each line of text it reads, so they
     * become line breaks.
     */
    public String decode(List<Integer> ids) {
        StringBuilder mapped = new StringBuilder();
        for (int id : ids) {
            String token = tokenById.get(id);
            if (token == null) {
                mapped.append(BYTE_TO_CHAR['\n']);
            } else if (id > UNKNOWN) {
                mapped.append(token);
            }
        }
        byte[] bytes = new byte[mapped.length()];
        int length = 0;
        for (int i = 0; i < mapped.length(); i++) {
            Integer b = CHAR_TO_BYTE.get(mapped.charAt(i));
            if (b != null) {
                bytes[length++] = (byte) (int) b;
            }
        }
        return new String(bytes, 0, length, StandardCharsets.UTF_8).trim();
    }

    /** Repeatedly joins the best-ranked neighbouring pair until none of the pairs is in the merge list. */
    private List<String> merge(String word) {
        List<String> pieces = new ArrayList<>();
        for (int i = 0; i < word.length(); i++) {
            pieces.add(String.valueOf(word.charAt(i)));
        }
        while (pieces.size() > 1) {
            int bestIndex = -1;
            int bestRank = Integer.MAX_VALUE;
            for (int i = 0; i < pieces.size() - 1; i++) {
                Integer rank = mergeRank.get(pieces.get(i) + " " + pieces.get(i + 1));
                if (rank != null && rank < bestRank) {
                    bestRank = rank;
                    bestIndex = i;
                }
            }
            if (bestIndex < 0) {
                break;
            }
            pieces.set(bestIndex, pieces.get(bestIndex) + pieces.get(bestIndex + 1));
            pieces.remove(bestIndex + 1);
        }
        return pieces;
    }
}
