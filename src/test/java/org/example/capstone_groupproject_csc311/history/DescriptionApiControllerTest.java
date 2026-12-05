package org.example.capstone_groupproject_csc311.history;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.Principal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DescriptionApiControllerTest {

    private DescriptionHistoryService historyService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        historyService = mock(DescriptionHistoryService.class);
        DescriptionApiController controller = new DescriptionApiController(historyService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private Principal principal(String username) {
        return () -> username;
    }

    @Test
    void listReturnsCurrentUsersDescriptions() throws Exception {
        when(historyService.listFor("alice")).thenReturn(List.of(
                new DescriptionView(1L, "photo.jpg", "A blue sky", Instant.now())
        ));

        mockMvc.perform(get("/api/descriptions").principal(principal("alice")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].fileName").value("photo.jpg"))
                .andExpect(jsonPath("$[0].description").value("A blue sky"));
    }

    @Test
    void saveReturnsCreatedDescription() throws Exception {
        DescriptionView saved = new DescriptionView(5L, "photo.jpg", "A blue sky", Instant.now());
        when(historyService.save(eq("alice"), eq("photo.jpg"), eq("A blue sky"))).thenReturn(saved);

        mockMvc.perform(post("/api/descriptions")
                        .principal(principal("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"photo.jpg\",\"description\":\"A blue sky\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.fileName").value("photo.jpg"));
    }

    @Test
    void saveReturnsBadRequestWhenServiceRejectsPayload() throws Exception {
        when(historyService.save(any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Description must not be empty."));

        mockMvc.perform(post("/api/descriptions")
                        .principal(principal("alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"photo.jpg\",\"description\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Description must not be empty."));
    }

    @Test
    void deleteReturnsNoContentWhenOwnedByUser() throws Exception {
        when(historyService.delete("alice", 7L)).thenReturn(true);

        mockMvc.perform(delete("/api/descriptions/7").principal(principal("alice")))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteReturnsNotFoundWhenRecordNotOwnedOrMissing() throws Exception {
        when(historyService.delete("alice", 7L)).thenReturn(false);

        mockMvc.perform(delete("/api/descriptions/7").principal(principal("alice")))
                .andExpect(status().isNotFound());
    }
}