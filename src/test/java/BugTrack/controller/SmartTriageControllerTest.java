package BugTrack.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import BugTrack.dto.BugTriageRequest;
import BugTrack.dto.BugTriageResponse;
import BugTrack.model.BugCategory;
import BugTrack.model.Priority;
import BugTrack.model.Severity;
import BugTrack.security.JwtAuthenticationFilter;
import BugTrack.security.SecurityConfig;
import BugTrack.service.JwtService;
import BugTrack.service.SmartTriageService;

@WebMvcTest(SmartTriageController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class SmartTriageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SmartTriageService smartTriageService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @Test
    @WithMockUser(roles = "TEAM_LEAD")
    void suggestTriage_returnsSuggestionsForAuthenticatedUser() throws Exception {
        BugTriageResponse response = new BugTriageResponse(
                BugCategory.DATABASE,
                Priority.HIGH,
                Severity.MAJOR,
                "Category suggested as DATABASE based on keyword(s): mysql.",
                List.of("mysql", "error"));

        when(smartTriageService.suggestTriage(any(BugTriageRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/bugs/triage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"MySQL error\",\"description\":\"Query fails\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("DATABASE"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.severity").value("MAJOR"))
                .andExpect(jsonPath("$.explanation").value("Category suggested as DATABASE based on keyword(s): mysql."));
    }

    @Test
    void suggestTriage_requiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/bugs/triage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"MySQL error\",\"description\":\"Query fails\"}"))
                .andExpect(status().isUnauthorized());
    }
}
