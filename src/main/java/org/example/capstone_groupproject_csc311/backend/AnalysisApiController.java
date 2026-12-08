package org.example.capstone_groupproject_csc311.backend;

import org.example.capstone_groupproject_csc311.service.ImageAnalysisService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Map;

/**
 * POST /api/analyze           describe the uploaded picture (no sign-in needed)
 * GET  /api/analyze/progress  what the running analysis is doing, for the status line
 */
@RestController
@RequestMapping("/api/analyze")
public class AnalysisApiController {
    private static final long MAX_PIXELS = 4096L * 4096L;
    private static final String UNREADABLE = "That file is not an image this app can read.";

    public record Progress(String message) {
    }

    private final ImageAnalysisService analysis;

    public AnalysisApiController(ImageAnalysisService analysis) {
        this.analysis = analysis;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImageAnalysisService.Analysis analyze(
            @RequestParam("image") MultipartFile image,
            @RequestParam(name = "fileName", defaultValue = "image") String fileName) {
        return analysis.analyze(read(image), fileName);
    }

    @GetMapping("/progress")
    public Progress progress() {
        return new Progress(analysis.progress());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    /** Checks the picture's size before decoding it, so a tiny file cannot fill the memory. */
    private static BufferedImage read(MultipartFile file) {
        try (InputStream input = file.getInputStream();
             ImageInputStream stream = ImageIO.createImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException(UNREADABLE);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new IllegalArgumentException("That image is too large.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException(UNREADABLE, exception);
        }
    }
}
