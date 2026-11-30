package org.example.capstone_groupproject_csc311.history;

import java.time.Instant;

/** What the API and the history page show for a saved description (no user or password data). */
public record DescriptionView(Long id, String fileName, String description, Instant createdAt) {

    static DescriptionView from(ImageDescription saved) {
        return new DescriptionView(saved.getId(), saved.getFileName(),
                saved.getDescription(), saved.getCreatedAt());
    }
}
