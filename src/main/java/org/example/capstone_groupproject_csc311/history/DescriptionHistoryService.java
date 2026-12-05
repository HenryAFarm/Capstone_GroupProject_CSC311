package org.example.capstone_groupproject_csc311.history;

import org.example.capstone_groupproject_csc311.UserProfile.ProfileRepository;
import org.example.capstone_groupproject_csc311.UserProfile.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
    public DescriptionView save(String username, String fileName, String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description must not be empty.");
        }
        String text = description.strip();
        if (text.length() > ImageDescription.MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException("Description must be at most "
                    + ImageDescription.MAX_DESCRIPTION_LENGTH + " characters.");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name must not be empty.");
        }
        String name = fileName.strip();
        if (name.length() > ImageDescription.MAX_FILE_NAME_LENGTH) {
            throw new IllegalArgumentException("File name must be at most "
                    + ImageDescription.MAX_FILE_NAME_LENGTH + " characters.");
        }

        User owner = users.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Unknown user: " + username));
        return DescriptionView.from(descriptions.save(new ImageDescription(owner, name, text)));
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
}
