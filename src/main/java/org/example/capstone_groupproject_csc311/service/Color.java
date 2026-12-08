package org.example.capstone_groupproject_csc311.service;

import java.awt.image.BufferedImage;

/**
 * One pixel's color, with the same method names and math as JavaFX's Color, so the captioner and
 * classifier behave as before on a server without JavaFX. Components run 0 to 1; hue runs 0 to 360.
 * "Brightness" is the largest of red, green and blue (HSB), not perceived lightness.
 */
record Color(double red, double green, double blue, double opacity) {

    static Color at(BufferedImage image, int x, int y) {
        int argb = image.getRGB(x, y);
        return new Color(((argb >> 16) & 0xFF) / 255.0, ((argb >> 8) & 0xFF) / 255.0,
                (argb & 0xFF) / 255.0, ((argb >>> 24) & 0xFF) / 255.0);
    }

    static Color color(double red, double green, double blue) {
        return new Color(red, green, blue, 1.0);
    }

    double getRed() {
        return red;
    }

    double getGreen() {
        return green;
    }

    double getBlue() {
        return blue;
    }

    double getOpacity() {
        return opacity;
    }

    double getBrightness() {
        return Math.max(red, Math.max(green, blue));
    }

    double getSaturation() {
        double max = getBrightness();
        return max == 0 ? 0 : (max - Math.min(red, Math.min(green, blue))) / max;
    }

    double getHue() {
        double max = getBrightness();
        double range = max - Math.min(red, Math.min(green, blue));
        if (range == 0) {
            return 0;
        }
        double sector = max == red ? (green - blue) / range
                : max == green ? 2 + (blue - red) / range
                : 4 + (red - green) / range;
        double hue = sector * 60;
        return hue < 0 ? hue + 360 : hue;
    }
}
