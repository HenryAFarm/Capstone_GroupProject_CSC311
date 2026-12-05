package org.example.capstone_groupproject_csc311.history;

import org.example.capstone_groupproject_csc311.UserProfile.ProfileRepository;
import org.example.capstone_groupproject_csc311.UserProfile.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DescriptionHistoryServiceTest {

    @Mock
    private ImageDescriptionRepository descriptions;

    @Mock
    private ProfileRepository users;

    private DescriptionHistoryService service;

    @BeforeEach
    void setUp() {
        service = new DescriptionHistoryService(descriptions, users);
    }

    @Test
    void saveRejectsBlankDescription() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.save("alice", "photo.jpg", "   "));
        assertEquals("Description must not be empty.", ex.getMessage());
    }

    @Test
    void saveRejectsTooLongDescription() {
        String tooLong = "x".repeat(ImageDescription.MAX_DESCRIPTION_LENGTH + 1);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.save("alice", "photo.jpg", tooLong));

        assertTrue(ex.getMessage().contains("Description must be at most"));
    }

    @Test
    void saveRejectsUnknownUser() {
        when(users.findByUsername("alice")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.save("alice", "photo.jpg", "Nice view"));

        assertEquals("Unknown user: alice", ex.getMessage());
        verify(descriptions, never()).save(any());
    }

    @Test
    void saveTrimsFieldsAndCapsFileNameLength() {
        User owner = new User("alice", "hash");
        String longName = "a".repeat(ImageDescription.MAX_FILE_NAME_LENGTH + 20);
        when(users.findByUsername("alice")).thenReturn(Optional.of(owner));
        when(descriptions.save(any(ImageDescription.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DescriptionView result = service.save("alice", "  " + longName + "  ", "  Nice view  ");

        assertNotNull(result);
        assertEquals(ImageDescription.MAX_FILE_NAME_LENGTH, result.fileName().length());
        assertEquals("Nice view", result.description());
    }

    @Test
    void deleteReturnsTrueWhenDescriptionBelongsToUser() {
        User owner = new User("alice", "hash");
        ImageDescription saved = new ImageDescription(owner, "f.jpg", "text");
        when(descriptions.findByIdAndOwnerUsername(1L, "alice")).thenReturn(Optional.of(saved));

        boolean deleted = service.delete("alice", 1L);

        assertTrue(deleted);
        verify(descriptions).delete(saved);
    }

    @Test
    void deleteReturnsFalseWhenDescriptionBelongsToAnotherUserOrMissing() {
        when(descriptions.findByIdAndOwnerUsername(1L, "alice")).thenReturn(Optional.empty());

        boolean deleted = service.delete("alice", 1L);

        assertFalse(deleted);
        verify(descriptions, never()).delete(any());
    }

    @Test
    void listForMapsRepositoryResults() {
        User owner = new User("alice", "hash");
        ImageDescription first = new ImageDescription(owner, "a.jpg", "desc a");
        ImageDescription second = new ImageDescription(owner, "b.jpg", "desc b");
        when(descriptions.findByOwnerUsernameOrderByCreatedAtDesc("alice"))
                .thenReturn(List.of(first, second));

        List<DescriptionView> result = service.listFor("alice");

        assertEquals(2, result.size());
        assertEquals("a.jpg", result.get(0).fileName());
        assertEquals("desc b", result.get(1).description());
    }
}
