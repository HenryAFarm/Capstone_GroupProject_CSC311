package org.example.capstone_groupproject_csc311.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageFileValidatorTest {

    @TempDir
    Path tempDir;

    @Test
    void acceptsMatchingPngSignatureAndExtension() throws Exception {
        Path png = tempDir.resolve("photo.png");
        Files.write(png, new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0});

        assertDoesNotThrow(() -> ImageFileValidator.validate(png));
    }

    @Test
    void rejectsExtensionWithoutMatchingSignature() throws Exception {
        Path fake = tempDir.resolve("photo.jpg");
        Files.write(fake, "not an image".getBytes());

        assertThrows(IllegalArgumentException.class, () -> ImageFileValidator.validate(fake));
    }

    @Test
    void rejectsUnsupportedExtension() throws Exception {
        Path file = tempDir.resolve("photo.webp");
        Files.write(file, new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});

        assertThrows(IllegalArgumentException.class, () -> ImageFileValidator.validate(file));
    }

    @Test
    void rejectsFilesOverSizeLimit() throws Exception {
        Path large = tempDir.resolve("photo.bmp");
        Files.write(large, new byte[(int) ImageFileValidator.MAX_IMAGE_BYTES + 1]);

        assertThrows(IllegalArgumentException.class, () -> ImageFileValidator.validate(large));
    }

    @Test
    void recognizesSupportedSignatures() {
        assertTrue(ImageFileValidator.looksLikeSupportedImage(
                new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff}));
        assertTrue(ImageFileValidator.looksLikeSupportedImage("GIF89a".getBytes()));
        assertTrue(ImageFileValidator.looksLikeSupportedImage("BM".getBytes()));
    }
}
