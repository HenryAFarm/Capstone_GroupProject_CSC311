package org.example.capstone_groupproject_csc311.service.florence;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs the real model, so it only runs when the model files are already on this computer
 * (after the app has been used once, or when -Dflorence.dir=... points at them). It is skipped otherwise,
 * which keeps normal builds fast and offline.
 */
class FlorenceGeneratorIntegrationTest {
    @Test
    void theModelWritesSomethingForAPicture() throws Exception {
        String override = System.getProperty("florence.dir");
        FlorenceModelFiles files = override == null ? new FlorenceModelFiles() : new FlorenceModelFiles(Path.of(override));
        assumeTrue(files.isDownloaded(), "Florence-2 is not downloaded on this computer");

        int width = 200;
        int height = 120;
        int[] picture = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean car = x > 40 && x < 160 && y > 40 && y < 90;
                picture[y * width + x] = car ? 0xFFCC1111 : 0xFFFFFFFF;
            }
        }
        float[] pixels = FlorenceImagePreprocessor.prepare(picture, width, height);

        try (FlorenceGenerator generator = new FlorenceGenerator(files)) {
            String caption = generator.generate(pixels, FlorenceGenerator.CAPTION_PROMPT);
            assertFalse(caption.isBlank(), "The model returned no text");
        }
    }
}
