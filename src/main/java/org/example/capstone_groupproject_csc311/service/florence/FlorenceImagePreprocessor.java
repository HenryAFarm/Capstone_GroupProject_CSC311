package org.example.capstone_groupproject_csc311.service.florence;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

/**
 * Turns a picture into the 768 x 768 float tensor Florence-2 expects:
 * squash to 768 x 768 with bicubic resampling, scale to 0..1, then subtract the mean and divide by the
 * standard deviation of each colour channel (the numbers in the model's preprocessor_config.json).
 * Output order is channels first (R plane, then G plane, then B plane).
 */
public final class FlorenceImagePreprocessor {
    public static final int SIZE = 768;
    private static final float[] MEAN = {0.485f, 0.456f, 0.406f};
    private static final float[] STD = {0.229f, 0.224f, 0.225f};

    private FlorenceImagePreprocessor() {
    }

    public static float[] prepare(Image image) {
        PixelReader reader = image == null ? null : image.getPixelReader();
        if (reader == null) {
            throw new IllegalArgumentException("The image does not contain readable pixel data.");
        }
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] argb = new int[width * height];
        reader.getPixels(0, 0, width, height,
                javafx.scene.image.PixelFormat.getIntArgbInstance(), argb, 0, width);
        return prepare(argb, width, height);
    }

    /** Same as prepare(Image) but works on raw ARGB pixels, so it can be tested without JavaFX. */
    public static float[] prepare(int[] argb, int width, int height) {
        // Resize one axis at a time. The horizontal pass produces SIZE columns for every source row.
        Weights horizontal = Weights.forAxis(width, SIZE);
        Weights vertical = Weights.forAxis(height, SIZE);
        float[][] wide = new float[3][height * SIZE];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < SIZE; x++) {
                float red = 0, green = 0, blue = 0;
                for (int k = 0; k < horizontal.count[x]; k++) {
                    int pixel = argb[y * width + horizontal.start[x] + k];
                    float weight = horizontal.values[x][k];
                    red += weight * ((pixel >> 16) & 0xFF);
                    green += weight * ((pixel >> 8) & 0xFF);
                    blue += weight * (pixel & 0xFF);
                }
                wide[0][y * SIZE + x] = red;
                wide[1][y * SIZE + x] = green;
                wide[2][y * SIZE + x] = blue;
            }
        }

        float[] output = new float[3 * SIZE * SIZE];
        for (int channel = 0; channel < 3; channel++) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    float sum = 0;
                    for (int k = 0; k < vertical.count[y]; k++) {
                        sum += vertical.values[y][k] * wide[channel][(vertical.start[y] + k) * SIZE + x];
                    }
                    float value = Math.max(0f, Math.min(255f, sum)) / 255f;
                    output[channel * SIZE * SIZE + y * SIZE + x] = (value - MEAN[channel]) / STD[channel];
                }
            }
        }
        return output;
    }

    /**
     * Bicubic (Catmull-Rom style, a = -0.5) weights for shrinking or stretching one axis.
     * When shrinking, the kernel is widened by the scale factor so the result is smooth, not jagged.
     */
    private static final class Weights {
        final int[] start;
        final int[] count;
        final float[][] values;

        private Weights(int outputSize) {
            start = new int[outputSize];
            count = new int[outputSize];
            values = new float[outputSize][];
        }

        static Weights forAxis(int inputSize, int outputSize) {
            Weights weights = new Weights(outputSize);
            double scale = (double) inputSize / outputSize;
            double filterScale = Math.max(scale, 1.0);
            double support = 2.0 * filterScale;
            for (int out = 0; out < outputSize; out++) {
                double center = (out + 0.5) * scale;
                int first = Math.max(0, (int) Math.floor(center - support + 0.5));
                int last = Math.min(inputSize, (int) Math.floor(center + support + 0.5));
                int taps = Math.max(1, last - first);
                float[] row = new float[taps];
                double total = 0;
                for (int k = 0; k < taps; k++) {
                    double weight = cubic((first + k + 0.5 - center) / filterScale);
                    row[k] = (float) weight;
                    total += weight;
                }
                if (total == 0) {
                    row[0] = 1;
                    total = 1;
                }
                for (int k = 0; k < taps; k++) {
                    row[k] /= (float) total;
                }
                weights.start[out] = Math.min(first, inputSize - 1);
                weights.count[out] = taps;
                weights.values[out] = row;
            }
            return weights;
        }

        private static double cubic(double distance) {
            double x = Math.abs(distance);
            final double a = -0.5;
            if (x < 1) {
                return ((a + 2) * x - (a + 3)) * x * x + 1;
            }
            if (x < 2) {
                return (((x - 5) * x + 8) * x - 4) * a;
            }
            return 0;
        }
    }
}
