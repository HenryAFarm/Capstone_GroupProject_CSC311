package org.example.capstone_groupproject_csc311.history;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.example.capstone_groupproject_csc311.history.DescriptionHistoryService.DuplicateImageException;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * JSON API for the logged-in user's description history.
 * GET    /api/descriptions       list mine, newest first
 * POST   /api/descriptions       save one: {"fileName": "...", "description": "...", "imageHash": "..."}
 * DELETE /api/descriptions/{id}  delete one of mine
 */
@RestController
@RequestMapping("/api/descriptions")
public class DescriptionApiController {

    public record NewDescription(String fileName, String description, String imageHash) {
    }

    private final DescriptionHistoryService history;

    public DescriptionApiController(DescriptionHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public List<DescriptionView> list(Principal user) {
        return history.listFor(user.getName());
    }

    @PostMapping
    public ResponseEntity<DescriptionView> save(@RequestBody NewDescription body, Principal user) {
        DescriptionView saved = history.save(user.getName(), body.fileName(), body.description(), body.imageHash());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id, Principal user) {
        return history.delete(user.getName(), id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(DuplicateImageException.class)
    public ResponseEntity<Map<String, String>> duplicateImage(DuplicateImageException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }
}
