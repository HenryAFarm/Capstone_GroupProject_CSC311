package org.example.capstone_groupproject_csc311.service.florence;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlorenceImagePreprocessorTest {
    private static final int PLANE = FlorenceImagePreprocessor.SIZE * FlorenceImagePreprocessor.SIZE;

    @Test
    void outputHasThreeFullPlanes() {
        float[] output = FlorenceImagePreprocessor.prepare(new int[4 * 3], 4, 3);
        assertEquals(3 * PLANE, output.length);
    }

    @Test
    void solidColourIsNormalisedWithTheModelsMeanAndDeviation() {
        int[] pixels = new int[10 * 6];
        Arrays.fill(pixels, 0xFF000000 | (255 << 16) | (0 << 8) | 51);
        float[] output = FlorenceImagePreprocessor.prepare(pixels, 10, 6);

        assertEquals((1.0f - 0.485f) / 0.229f, output[0], 1e-3);
        assertEquals((0.0f - 0.456f) / 0.224f, output[PLANE + 1000], 1e-3);
        assertEquals((0.2f - 0.406f) / 0.225f, output[2 * PLANE + PLANE - 1], 1e-3);
    }

    @Test
    void leftAndRightHalvesStayOnTheirOwnSides() {
        int width = 8;
        int[] pixels = new int[width * 8];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * width + x] = x < 4 ? 0xFFFFFFFF : 0xFF000000;
            }
        }
        float[] output = FlorenceImagePreprocessor.prepare(pixels, width, 8);
        int row = 100 * FlorenceImagePreprocessor.SIZE;
        assertEquals((1.0f - 0.485f) / 0.229f, output[row + 5], 1e-2);
        assertEquals((0.0f - 0.485f) / 0.229f, output[row + FlorenceImagePreprocessor.SIZE - 5], 1e-2);
    }
}
