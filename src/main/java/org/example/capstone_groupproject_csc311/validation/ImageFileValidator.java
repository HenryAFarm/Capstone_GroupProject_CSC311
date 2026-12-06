package org.example.capstone_groupproject_csc311.validation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

public final class ImageFileValidator {

    public static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "bmp");

    private ImageFileValidator() {
    }

    public static void validate(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("An image file is required.");
        }

        try {
            long size = Files.size(path);
            if (size <= 0) {
                throw new IllegalArgumentException("The image file is empty.");
            }
            if (size > MAX_IMAGE_BYTES) {
                throw new IllegalArgumentException("The image must be at most 20 MB.");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("The image file could not be read.", exception);
        }

        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !ALLOWED_EXTENSIONS.contains(name.substring(dot + 1))) {
            throw new IllegalArgumentException("Only PNG, JPG, JPEG, GIF, and BMP images are supported.");
        }

        try (InputStream input = Files.newInputStream(path)) {
            byte[] header = input.readNBytes(16);
            if (!looksLikeSupportedImage(header)) {
                throw new IllegalArgumentException("The selected file is not a supported image.");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("The image file could not be read.", exception);
        }
    }

    public static boolean looksLikeSupportedImage(byte[] header) {
        if (header == null) {
            return false;
        }

        if (header.length >= 2
                && (header[0] & 0xff) == 0x42
                && (header[1] & 0xff) == 0x4d) {
            return true;
        }

        if (header.length < 3) {
            return false;
        }

        if (header.length >= 8
                && (header[0] & 0xff) == 0x89
                && header[1] == 0x50
                && header[2] == 0x4e
                && header[3] == 0x47
                && header[4] == 0x0d
                && header[5] == 0x0a
                && header[6] == 0x1a
                && header[7] == 0x0a) {
            return true;
        }

        if (header.length >= 3
                && (header[0] & 0xff) == 0xff
                && (header[1] & 0xff) == 0xd8
                && (header[2] & 0xff) == 0xff) {
            return true;
        }

        if (header.length >= 6
                && header[0] == 'G' && header[1] == 'I' && header[2] == 'F'
                && header[3] == '8' && (header[4] == '7' || header[4] == '9')
                && header[5] == 'a') {
            return true;
        }

        return false;
    }
}
