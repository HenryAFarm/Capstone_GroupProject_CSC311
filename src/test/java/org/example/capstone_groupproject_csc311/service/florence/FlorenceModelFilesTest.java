package org.example.capstone_groupproject_csc311.service.florence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlorenceModelFilesTest {
    @Test
    void everyFileIsStillToDownloadWhenTheFolderIsEmpty(@TempDir Path directory) {
        FlorenceModelFiles files = new FlorenceModelFiles(directory);
        long expected = FlorenceModelFiles.VISION_ENCODER.bytes() + FlorenceModelFiles.TOKEN_EMBEDDER.bytes()
                + FlorenceModelFiles.TEXT_ENCODER.bytes() + FlorenceModelFiles.DECODER.bytes()
                + FlorenceModelFiles.VOCABULARY.bytes() + FlorenceModelFiles.MERGES.bytes();
        assertEquals(expected, files.bytesToDownload());
        assertFalse(files.isDownloaded());
    }

    @Test
    void aFileOfTheWrongSizeDoesNotCountAsDownloaded(@TempDir Path directory) throws IOException {
        FlorenceModelFiles files = new FlorenceModelFiles(directory);
        Files.writeString(files.pathOf(FlorenceModelFiles.MERGES), "cut off half way");
        assertFalse(files.isDownloaded());
    }

    @Test
    void fileNamesAreFlatSoTheyCanLiveInOneFolder(@TempDir Path directory) {
        Path path = new FlorenceModelFiles(directory).pathOf(FlorenceModelFiles.VISION_ENCODER);
        assertEquals(directory, path.getParent());
        assertTrue(path.getFileName().toString().endsWith("vision_encoder_quantized.onnx"));
    }

    @Test
    void sha256MatchesTheKnownValueForAnEmptyFile(@TempDir Path directory) throws IOException {
        Path empty = Files.createFile(directory.resolve("empty"));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                FlorenceModelFiles.sha256(empty));
    }
}
