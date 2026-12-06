package org.example.capstone_groupproject_csc311.backend;

import org.example.capstone_groupproject_csc311.UserProfile.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RegisterControllerTest {

    private ProfileService profileService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        profileService = mock(ProfileService.class);
        RegisterController controller = new RegisterController(profileService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers((viewName, locale) -> new org.springframework.web.servlet.View() {
                    @Override
                    public String getContentType() {
                        return "text/html";
                    }

                    @Override
                    public void render(
                            java.util.Map<String, ?> model,
                            jakarta.servlet.http.HttpServletRequest request,
                            jakarta.servlet.http.HttpServletResponse response) {
                        // no-op view for standalone controller tests
                    }
                })
                .build();
    }

    @Test
    void registerRejectsTooShortUsername() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "ab")
                        .param("password", "Strong#Pass1"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attribute("error", "Username must be at least 3 characters long."));
    }

    @Test
    void registerRejectsInvalidPassword() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "alice")
                        .param("password", "weak"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attribute("error", PasswordRequirements.ERROR_MESSAGE));
    }

    @Test
    void registerRejectsDuplicateUsername() throws Exception {
        when(profileService.register(eq("alice"), anyString())).thenReturn(false);

        mockMvc.perform(post("/register")
                        .param("username", "alice")
                        .param("password", "Strong#Pass1"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attribute("error", "That username is already taken."));
    }

}