package org.example.capstone_groupproject_csc311.history;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * JSON API for the logged-in user's description history.
 * GET    /api/descriptions       list mine, newest first
 * POST   /api/descriptions       save one: {"fileName": "...", "description": "..."}
 * DELETE /api/descriptions/{id}  delete one of mine
 */
@RestController
@RequestMapping("/api/descriptions")
public class DescriptionApiController {

    public record NewDescription(
            @NotBlank(message = "File name must not be blank")
            @Size(max = ImageDescription.MAX_FILE_NAME_LENGTH,
                    message = "File name must be at most 255 characters")
            String fileName,

            @NotBlank(message = "Description must not be blank")
            @Size(max = ImageDescription.MAX_DESCRIPTION_LENGTH,
                    message = "Description must be at most 4000 characters")
            String description) {
    }

    public record CsrfTokenView(String headerName, String token) {
    }

    private final DescriptionHistoryService history;

    public DescriptionApiController(DescriptionHistoryService history) {
        this.history = history;
    }

    @GetMapping("/csrf")
    public CsrfTokenView csrfToken(@RequestAttribute("_csrf") CsrfToken csrfToken) {
        return new CsrfTokenView(csrfToken.getHeaderName(), csrfToken.getToken());
    }

    @GetMapping
    public List<DescriptionView> list(Principal user) {
        return history.listFor(user.getName());
    }

    @PostMapping
    public ResponseEntity<DescriptionView> save(@Valid @RequestBody NewDescription body, Principal user) {
        DescriptionView saved = history.save(user.getName(), body.fileName(), body.description());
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
}
