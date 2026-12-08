package org.example.capstone_groupproject_csc311.history;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.example.capstone_groupproject_csc311.UserProfile.User;

import java.time.Instant;

/** One saved image description, owned by the user who created it. */
@Entity
@Table(name = "image_descriptions", uniqueConstraints = {
        @UniqueConstraint(name = "uq_image_descriptions_user_hash", columnNames = {"user_id", "image_hash"})
})
public class ImageDescription {

    public static final int MAX_FILE_NAME_LENGTH = 255;
    public static final int MAX_DESCRIPTION_LENGTH = 4000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = MAX_FILE_NAME_LENGTH)
    private String fileName;

    @Column(nullable = false, length = MAX_DESCRIPTION_LENGTH)
    private String description;

    // Nullable for history entries created before duplicate-image detection was added.
    @Column(length = 64)
    private String imageHash;

    @Column(nullable = false)
    private Instant createdAt;

    protected ImageDescription() {
        // for JPA
    }

    public ImageDescription(User owner, String fileName, String description, String imageHash) {
        this.owner = owner;
        this.fileName = fileName;
        this.description = description;
        this.imageHash = imageHash;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getOwner() {
        return owner;
    }

    public String getFileName() {
        return fileName;
    }

    public String getDescription() {
        return description;
    }

    public String getImageHash() {
        return imageHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
