package org.example.capstone_groupproject_csc311.backend;

import org.example.capstone_groupproject_csc311.UserProfile.ProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Creating an account. Signing in and out are handled by Spring Security (see SecurityConfig). */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {
    private static final int MAX_USERNAME_LENGTH = 255;
    private static final int MAX_PASSWORD_BYTES = 72;   // the most BCrypt accepts

    public record Registration(String username, String password, String email) {
    }

    private final ProfileService userService;

    public AuthApiController(ProfileService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody Registration request) {
        String username = request.username() == null ? "" : request.username().trim();
        String password = request.password();

        if (username.length() < 3) {
            return problem(HttpStatus.BAD_REQUEST, "Username must be at least 3 characters long.");
        }
        if (username.length() > MAX_USERNAME_LENGTH) {
            return problem(HttpStatus.BAD_REQUEST, "Username is too long.");
        }
        String email = request.email() == null ? "" : request.email().trim();
        if (!RecoveryApiController.looksLikeEmail(email)) {
            return problem(HttpStatus.BAD_REQUEST, "Enter a valid email address.");
        }
        if (!PasswordRequirements.isValid(password)) {
            return problem(HttpStatus.BAD_REQUEST, PasswordRequirements.ERROR_MESSAGE);
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return problem(HttpStatus.BAD_REQUEST, "Password is too long. Use 72 characters or fewer.");
        }
        if (userService.emailTaken(email)) {
            return problem(HttpStatus.CONFLICT, "That email is already used by another account.");
        }
        if (!userService.register(username, password, email)) {
            return problem(HttpStatus.CONFLICT, "That username is already taken.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    private static ResponseEntity<Map<String, String>> problem(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
