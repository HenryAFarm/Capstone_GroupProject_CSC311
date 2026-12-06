package org.example.capstone_groupproject_csc311.UserProfile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private ProfileRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private ProfileService service;

    @BeforeEach
    void setUp() {
        service = new ProfileService(repository, passwordEncoder);
    }

    @Test
    void registerSavesUserWithEncodedPasswordWhenUsernameIsAvailable() {
        when(repository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("Secure#Pass1")).thenReturn("hashed-password");

        boolean registered = service.register("alice", "Secure#Pass1");

        assertTrue(registered);
        verify(repository).save(any(User.class));
        verify(passwordEncoder).encode("Secure#Pass1");
    }

    @Test
    void registerReturnsFalseAndDoesNotSaveWhenUsernameAlreadyExists() {
        when(repository.existsByUsername("alice")).thenReturn(true);

        boolean registered = service.register("alice", "Secure#Pass1");

        assertFalse(registered);
        verify(passwordEncoder, never()).encode(any());
        verify(repository, never()).save(any(User.class));
    }

    @Test
    void findByUsernameDelegatesToRepository() {
        User user = new User("alice", "hashed");
        when(repository.findByUsername("alice")).thenReturn(Optional.of(user));

        Optional<User> found = service.findByUsername("alice");

        assertTrue(found.isPresent());
        assertEquals("alice", found.get().getUsername());
    }
}
