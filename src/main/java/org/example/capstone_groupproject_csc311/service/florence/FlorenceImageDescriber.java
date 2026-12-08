package org.example.capstone_groupproject_csc311.service.florence;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The one class the screen talks to. It downloads the model on first use, loads it once, and turns a
 * picture into a short caption followed by a longer description.
 */
public class FlorenceImageDescriber implements AutoCloseable {
    private static final String DETAILED_PROMPT = "Describe in detail what is shown in the image.";
    private static final String READ_LINES_PROMPT = "What is the text in the image, with regions?";

    private final FlorenceModelFiles files;
    private FlorenceGenerator generator;

    public FlorenceImageDescriber() {
        this(new FlorenceModelFiles());
    }

    public FlorenceImageDescriber(FlorenceModelFiles files) {
        this.files = files;
    }

    /** True once the model is on disk, so the caller knows whether the first run will have to download it. */
    public boolean isModelDownloaded() {
        return files.isDownloaded();
    }

    /** What the model found: a written description, and any words printed in the picture (empty if none). */
    public record Result(String description, String text) {
    }

    public synchronized Result describe(BufferedImage image, Consumer<String> status)
            throws IOException, InterruptedException {
        float[] pixels = FlorenceImagePreprocessor.prepare(image);
        ensureLoaded(status);
        if (status != null) {
            status.accept("Florence-2 is looking at the image (about 5 seconds).");
        }
        String caption = sentence(generator.generate(pixels, FlorenceGenerator.CAPTION_PROMPT));
        String detail = sentence(generator.generate(pixels, DETAILED_PROMPT));
        if (status != null) {
            status.accept("Florence-2 is reading any text in the image.");
        }
        String text = usableText(generator.generate(pixels, FlorenceGenerator.READ_TEXT_PROMPT));
        if (!text.isEmpty()) {
            // That answer runs separate lines together, so ask again for the text line by line. Only
            // asked when there is text, because this question reads junk into pictures that have none.
            String lines = joinLines(generator.generate(pixels, READ_LINES_PROMPT));
            text = lines.isEmpty() ? text : lines;
        }
        // The detailed answer usually repeats the caption's subject, so the short line goes first on its own.
        return new Result((caption + " " + detail).strip(), text);
    }

    private void ensureLoaded(Consumer<String> status) throws IOException, InterruptedException {
        if (generator != null) {
            return;
        }
        files.ensureDownloaded(status);
        if (status != null) {
            status.accept("Loading the Florence-2 image model.");
        }
        generator = new FlorenceGenerator(files);
    }

    /**
     * The text-reading question always produces an answer, even for a picture with no words
     * (a truck photo once came back as just "C"). Anything with fewer than three letters or digits
     * is treated as "no text" instead of being shown to the user.
     */
    static String usableText(String answer) {
        String trimmed = answer == null ? "" : answer.strip();
        long characters = trimmed.chars().filter(Character::isLetterOrDigit).count();
        return characters >= 3 ? trimmed : "";
    }

    /** Puts one space between the lines the model read, however many line breaks separate them. */
    static String joinLines(String answer) {
        return answer.strip().replaceAll("\\s*\\n\\s*", " ");
    }

    /** Capitalises the first letter and makes sure the text ends with a full stop. */
    static String sentence(String text) {
        String trimmed = text == null ? "" : text.strip();
        if (trimmed.isEmpty()) {
            return "";
        }
        String capitalised = trimmed.substring(0, 1).toUpperCase(Locale.ROOT) + trimmed.substring(1);
        return capitalised.matches(".*[.!?\"”]$") ? capitalised : capitalised + ".";
    }

    @Override
    public synchronized void close() {
        if (generator != null) {
            generator.close();
            generator = null;
        }
    }
}
