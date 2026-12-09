package org.example.capstone_groupproject_csc311.UserProfile;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ProfileService {
    private final ProfileRepository repository;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(ProfileRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean register(String username, String rawPassword, String email) {
        if (repository.existsByUsername(username)) {
            return false;
        }

        String hashedPassword = passwordEncoder.encode(rawPassword);
        repository.save(new User(username, hashedPassword, email));
        return true;
    }

    public boolean emailTaken(String email) {
        return repository.existsByEmailIgnoreCase(email);
    }

    public Optional<String> usernameForEmail(String email) {
        return repository.findByEmailIgnoreCase(email).map(User::getUsername);
    }

    /** Sets a new password when the username and sign-up email match (used when no mail server is set up). */
    public boolean resetPassword(String username, String email, String newPassword) {
        return repository.findByUsernameAndEmailIgnoreCase(username, email).map(user -> {
            user.setPassword(passwordEncoder.encode(newPassword));
            repository.save(user);
            return true;
        }).orElse(false);
    }

    public Optional<User> findByUsername(String username) {
        return repository.findByUsername(username);
    }
}
