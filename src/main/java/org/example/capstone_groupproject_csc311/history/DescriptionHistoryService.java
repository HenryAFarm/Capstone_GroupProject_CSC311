package org.example.capstone_groupproject_csc311.history;

import org.example.capstone_groupproject_csc311.UserProfile.ProfileRepository;
import org.example.capstone_groupproject_csc311.UserProfile.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Saves, lists and deletes a user's image descriptions.
 * Every method takes the username, so one user can never see or delete another user's history.
 */
@Service
public class DescriptionHistoryService {

    private final ImageDescriptionRepository descriptions;
    private final ProfileRepository users;

    public DescriptionHistoryService(ImageDescriptionRepository descriptions, ProfileRepository users) {
        this.descriptions = descriptions;
        this.users = users;
    }

    @Transactional
    public DescriptionView save(String username, String fileName, String description, String imageHash) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description must not be empty.");
        }
        String text = description.strip();
        if (text.length() > ImageDescription.MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException("Description must be at most "
                    + ImageDescription.MAX_DESCRIPTION_LENGTH + " characters.");
        }
        if (imageHash == null || !imageHash.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalArgumentException("Image fingerprint is invalid.");
        }
        String hash = imageHash.toLowerCase(Locale.ROOT);
        if (descriptions.existsByOwnerUsernameAndImageHash(username, hash)) {
            throw new DuplicateImageException();
        }
        String name = (fileName == null || fileName.isBlank()) ? "Unnamed image" : fileName.strip();
        if (name.length() > ImageDescription.MAX_FILE_NAME_LENGTH) {
            name = name.substring(0, ImageDescription.MAX_FILE_NAME_LENGTH);
        }

        User owner = users.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Unknown user: " + username));
        return DescriptionView.from(descriptions.saveAndFlush(new ImageDescription(owner, name, text, hash)));
    }

    @Transactional(readOnly = true)
    public List<DescriptionView> listFor(String username) {
        return descriptions.findByOwnerUsernameOrderByCreatedAtDesc(username).stream()
                .map(DescriptionView::from)
                .toList();
    }

    /** @return true if it was deleted, false if it does not exist or belongs to someone else */
    @Transactional
    public boolean delete(String username, Long id) {
        return descriptions.findByIdAndOwnerUsername(id, username)
                .map(found -> {
                    descriptions.delete(found);
                    return true;
                })
                .orElse(false);
    }

    public static class DuplicateImageException extends RuntimeException {
        public DuplicateImageException() {
            super("This image is already in your history.");
        }
    }
}
