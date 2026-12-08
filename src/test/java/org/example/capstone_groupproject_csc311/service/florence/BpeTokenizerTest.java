package org.example.capstone_groupproject_csc311.service.florence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BpeTokenizerTest {
    // \u0120 is how byte-level BPE writes a space, so "\u0120hi" means " hi".
    private static final String VOCABULARY = """
            {"<s>":0,"<pad>":1,"</s>":2,"<unk>":3,"h":4,"i":5,"hi":6,"\u0120":7,"\u0120h":8,"\u0120hi":9}
            """;
    private static final String MERGES = "#version: 0.2\n\u0120 h\n\u0120h i\nh i\n";

    @TempDir
    Path directory;
    private BpeTokenizer tokenizer;

    @BeforeEach
    void createTokenizer() throws IOException {
        Files.writeString(directory.resolve("vocab.json"), VOCABULARY);
        Files.writeString(directory.resolve("merges.txt"), MERGES);
        tokenizer = new BpeTokenizer(directory.resolve("vocab.json"), directory.resolve("merges.txt"));
    }

    @Test
    void encodingJoinsMergedPairsAndWrapsTheTextInStartAndEnd() {
        assertArrayEquals(new long[]{0, 6, 9, 2}, tokenizer.encode("hi hi"));
    }

    @Test
    void decodingRestoresTheOriginalTextAndSkipsSpecialTokens() {
        assertEquals("hi hi", tokenizer.decode(List.of(0, 6, 9, 2)));
    }

    @Test
    void positionMarkersOutsideTheVocabularyBecomeLineBreaks() {
        assertEquals("hi\n\n hi", tokenizer.decode(List.of(0, 6, 50300, 50301, 9, 50302, 2)));
    }

    @Test
    void aLetterWithNoMergeStaysAsOneToken() {
        assertArrayEquals(new long[]{0, 4, 2}, tokenizer.encode("h"));
    }

    @Test
    void textMadeOfUnknownCharactersIsReportedNotSilentlyDropped() {
        assertThrows(IllegalStateException.class, () -> tokenizer.encode("z"));
    }
}
