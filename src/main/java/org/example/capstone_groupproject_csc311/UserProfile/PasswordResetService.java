package org.example.capstone_groupproject_csc311.UserProfile;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/** Emails username reminders and one-time password reset links. */
@Service
public class PasswordResetService {
    private static final Duration LINK_LIFETIME = Duration.ofMinutes(30);

    private final ProfileRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;
    private final String baseUrl;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(ProfileRepository users, PasswordResetTokenRepository tokens,
                                PasswordEncoder passwordEncoder,
                                ObjectProvider<JavaMailSender> mailSender,
                                @Value("${app.mail.from}") String from,
                                @Value("${app.base-url}") String baseUrl) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.from = from;
        this.baseUrl = baseUrl;
    }

    /** True when an SMTP server is configured (SPRING_MAIL_HOST). */
    public boolean emailEnabled() {
        return mailSender.getIfAvailable() != null;
    }

    public void sendUsername(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(user -> send(user.getEmail(),
                "Your username",
                "Your Image Describer username is: " + user.getUsername()));
    }

    /** Sends a reset link when the email belongs to an account; says nothing either way. */
    @Transactional
    public void sendResetLink(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(user -> {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            tokens.deleteByUserId(user.getId());
            tokens.save(new PasswordResetToken(hash(token), user.getId(),
                    Instant.now().plus(LINK_LIFETIME)));
            send(user.getEmail(), "Reset your password",
                    "Open this link to choose a new password (valid for 30 minutes):\n"
                            + baseUrl + "/reset-password?token=" + token);
        });
    }

    public boolean isValid(String token) {
        return token != null && tokens.findByTokenHash(hash(token))
                .filter(found -> found.getExpiresAt().isAfter(Instant.now())).isPresent();
    }

    @Transactional
    public boolean resetPassword(String token, String newPassword) {
        if (!isValid(token)) {
            return false;
        }
        PasswordResetToken found = tokens.findByTokenHash(hash(token)).orElseThrow();
        users.findById(found.getUserId()).ifPresent(user -> {
            user.setPassword(passwordEncoder.encode(newPassword));
            users.save(user);
        });
        tokens.delete(found);
        return true;
    }

    private void send(String to, String subject, String text) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(to);
        mail.setSubject(subject);
        mail.setText(text);
        mailSender.getObject().send(mail);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
