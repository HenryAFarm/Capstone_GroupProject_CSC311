package org.example.capstone_groupproject_csc311.service.florence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class FlorenceImageDescriberTest {
    @Test
    void sentenceStartsWithACapitalAndEndsWithAFullStop() {
        assertEquals("A red truck with a black roof.", FlorenceImageDescriber.sentence("a red truck with a black roof"));
    }

    @Test
    void sentenceKeepsExistingPunctuation() {
        assertEquals("The truck is red.", FlorenceImageDescriber.sentence("  The truck is red.  "));
        assertEquals("Is it a truck?", FlorenceImageDescriber.sentence("is it a truck?"));
    }

    @Test
    void aSingleLetterFromThePictureIsNotShownAsText() {
        assertEquals("", FlorenceImageDescriber.usableText("C"));
        assertEquals("", FlorenceImageDescriber.usableText("  . "));
        assertEquals("", FlorenceImageDescriber.usableText(null));
    }

    @Test
    void realWordsAreKeptAsText() {
        assertEquals("Hello", FlorenceImageDescriber.usableText(" Hello "));
        assertEquals("EXIT 24", FlorenceImageDescriber.usableText("EXIT 24"));
    }

    @Test
    void separateLinesOfTextAreKeptApart() {
        assertEquals("STOP HERE Library", FlorenceImageDescriber.joinLines("STOP HERE\n\n\nLibrary\n"));
        assertEquals("Fresh Coffee served all day", FlorenceImageDescriber.joinLines("Fresh Coffee\n\n served all day"));
        assertEquals("EXIT 24", FlorenceImageDescriber.joinLines("EXIT 24"));
    }

    @Test
    void emptyAnswersStayEmpty() {
        assertEquals("", FlorenceImageDescriber.sentence("   "));
        assertEquals("", FlorenceImageDescriber.sentence(null));
    }

    @Test
    void anEmptyModelFolderIsNotReportedAsDownloaded(@TempDir Path directory) {
        assertFalse(new FlorenceModelFiles(directory).isDownloaded());
        assertFalse(new FlorenceImageDescriber(new FlorenceModelFiles(directory)).isModelDownloaded());
    }
}
