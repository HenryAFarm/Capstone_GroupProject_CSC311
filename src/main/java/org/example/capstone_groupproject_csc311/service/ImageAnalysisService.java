package org.example.capstone_groupproject_csc311.service;

import jakarta.annotation.PreDestroy;
import org.example.capstone_groupproject_csc311.service.florence.FlorenceImageDescriber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

/**
 * Describes one picture: Florence-2 first, then the small MobileNet classifier and color description
 * if Florence-2 cannot run. This is the order the JavaFX screen used.
 */
@Service
public class ImageAnalysisService {
    private static final String FLORENCE_NOTE =
            "Written by Florence-2, an AI model that runs on this computer. It can still be wrong.";
    private static final String BASIC_NOTE =
            "This is a guess from colors and a small recognition model. It can be wrong.";

    /** The whole description, a line about how it was made, and a caution to show under the detail. */
    public record Analysis(String description, String status, String note) {
    }

    private final ImageCaptioner imageCaptioner = new ImageCaptioner();
    private final LocalImageClassifier imageClassifier = new LocalImageClassifier();
    private final FlorenceImageDescriber florenceDescriber = new FlorenceImageDescriber();
    private final boolean florenceEnabled;
    private volatile String progress = "";

    public ImageAnalysisService(@Value("${app.florence.enabled:true}") boolean florenceEnabled) {
        this.florenceEnabled = florenceEnabled;
    }

    /** What the current analysis is doing, or empty when none is running. */
    public String progress() {
        return progress;
    }

    /** One picture at a time: the models are large and the app runs on one person's computer. */
    public synchronized Analysis analyze(BufferedImage image, String fileName) {
        try {
            return describe(image, fileName);
        } finally {
            progress = "";
        }
    }

    private Analysis describe(BufferedImage image, String fileName) {
        // Also rejects pictures with no visible pixels before any model is loaded.
        String colorCaption = imageCaptioner.generateCaption(image);

        if (florenceEnabled) {
            try {
                FlorenceImageDescriber.Result found = florenceDescriber.describe(image, this::report);
                return new Analysis(withText(found.text(), found.description()),
                        "Selected: " + fileName + " - described by the local Florence-2 model.", FLORENCE_NOTE);
            } catch (IOException | RuntimeException exception) {
                report("Florence-2 is unavailable (" + exception.getMessage()
                        + "). Trying the smaller image model.");
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return new Analysis(colorCaption, "The image analysis was interrupted.", BASIC_NOTE);
            }
        }

        report("Running local image recognition (first use may download a 3.7 MB model).");
        try {
            List<String> likelySubjects = imageClassifier.classify(image);
            return new Analysis(imageCaptioner.generateCaption(image, likelySubjects),
                    "Selected: " + fileName + " - analyzed locally.", BASIC_NOTE);
        } catch (IOException exception) {
            return new Analysis(colorCaption,
                    "Local subject recognition unavailable; showing color description. "
                            + exception.getMessage(), BASIC_NOTE);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new Analysis(colorCaption,
                    "Local subject recognition was interrupted; showing color description.", BASIC_NOTE);
        }
    }

    private void report(String message) {
        progress = message;
    }

    /** Puts the words found in the image first, so they appear in the short summary. */
    static String withText(String foundText, String caption) {
        if (foundText == null || foundText.isBlank()) {
            return caption;
        }
        return "The image contains the text “" + foundText.strip() + "”. " + caption;
    }

    @PreDestroy
    void close() {
        imageClassifier.close();
        florenceDescriber.close();
    }
}
