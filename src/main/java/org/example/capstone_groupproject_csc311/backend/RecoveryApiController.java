package org.example.capstone_groupproject_csc311.backend;

import org.example.capstone_groupproject_csc311.UserProfile.PasswordResetService;
import org.example.capstone_groupproject_csc311.UserProfile.ProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Forgot username and forgot password. With an email server configured (SPRING_MAIL_HOST) the username
 * and a one-time reset link are emailed; without one, the username and sign-up email are checked directly
 * so the app still works on any computer.
 */
@RestController
@RequestMapping("/api/auth")
public class RecoveryApiController {
    private static final int MAX_PASSWORD_BYTES = 72;   // the most BCrypt accepts

    public record Email(String email) {
    }

    public record PasswordForgotten(String username, String email, String password) {
    }

    public record Reset(String token, String password) {
    }

    private final ProfileService userService;
    private final PasswordResetService resets;

    public RecoveryApiController(ProfileService userService, PasswordResetService resets) {
        this.userService = userService;
        this.resets = resets;
    }

    static boolean looksLikeEmail(String email) {
        return email != null && email.length() <= 254 && email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    /** Tells the screens whether recovery is by email or by typing the username and email. */
    @GetMapping("/recovery")
    public Map<String, Boolean> recovery() {
        return Map.of("emailed", resets.emailEnabled());
    }

    @PostMapping("/forgot-username")
    public ResponseEntity<Map<String, Object>> forgotUsername(@RequestBody Email request) {
        String email = request.email() == null ? "" : request.email().trim();
        if (resets.emailEnabled()) {
            resets.sendUsername(email);
            return ResponseEntity.ok(Map.of("emailed", true));
        }
        return userService.usernameForEmail(email)
                .map(name -> ResponseEntity.ok(Map.<String, Object>of("emailed", false, "username", name)))
                .orElseGet(() -> problem(HttpStatus.NOT_FOUND, "No account uses that email."));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@RequestBody PasswordForgotten request) {
        String email = request.email() == null ? "" : request.email().trim();
        if (resets.emailEnabled()) {
            resets.sendResetLink(email);
            return ResponseEntity.ok(Map.of("emailed", true));
        }
        String username = request.username() == null ? "" : request.username().trim();
        ResponseEntity<Map<String, Object>> invalid = checkPassword(request.password());
        if (invalid != null) {
            return invalid;
        }
        if (!userService.resetPassword(username, email, request.password())) {
            return problem(HttpStatus.NOT_FOUND, "That username and email do not match an account.");
        }
        return ResponseEntity.ok(Map.of("emailed", false));
    }

    /** Lets the reset page say at once whether its link is still good. */
    @GetMapping("/reset-password")
    public ResponseEntity<Void> checkLink(@RequestParam(name = "token", required = false) String token) {
        return resets.isValid(token) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> reset(@RequestBody Reset request) {
        ResponseEntity<Map<String, Object>> invalid = checkPassword(request.password());
        if (invalid != null) {
            return invalid;
        }
        if (!resets.resetPassword(request.token(), request.password())) {
            return problem(HttpStatus.GONE, "This reset link is invalid, already used, or has expired.");
        }
        return ResponseEntity.noContent().build();
    }

    private static ResponseEntity<Map<String, Object>> checkPassword(String password) {
        if (!PasswordRequirements.isValid(password)) {
            return problem(HttpStatus.BAD_REQUEST, PasswordRequirements.ERROR_MESSAGE);
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return problem(HttpStatus.BAD_REQUEST, "Password is too long. Use 72 characters or fewer.");
        }
        return null;
    }

    private static ResponseEntity<Map<String, Object>> problem(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
