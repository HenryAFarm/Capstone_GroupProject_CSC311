package org.example.capstone_groupproject_csc311.history;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImageDescriptionRepository extends JpaRepository<ImageDescription, Long> {

    /** Newest first, only this user's descriptions. */
    List<ImageDescription> findByOwnerUsernameOrderByCreatedAtDesc(String username);

    /** Finds a description only if it belongs to this user. */
    Optional<ImageDescription> findByIdAndOwnerUsername(Long id, String username);

    /** Checks whether this user has already saved the same image. */
    boolean existsByOwnerUsernameAndImageHash(String username, String imageHash);
}
