package BugTrack.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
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

import BugTrack.dto.BugUpdateRequest;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.BugCategory;
import BugTrack.model.BugStatus;
import BugTrack.model.Priority;
import BugTrack.model.Severity;
import BugTrack.security.AccessControlService;
import BugTrack.security.JwtAuthenticationFilter;
import BugTrack.security.SecurityConfig;
import BugTrack.service.BugService;
import BugTrack.service.JwtService;
import BugTrack.service.UserService;

@WebMvcTest(BugController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@WithMockUser(roles = "ADMIN")
class BugControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BugService bugService;

    @MockitoBean
    private UserService userService;

    @MockitoBean(name = "access")
    private AccessControlService accessControlService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void allowAdminAccess() {
        when(accessControlService.isAdmin(any())).thenReturn(true);
        when(accessControlService.canViewBug(any(), any())).thenReturn(true);
        when(accessControlService.canCreateBugInProject(any(), any())).thenReturn(true);
        when(accessControlService.canManageBug(any(), any(), any())).thenReturn(true);
        when(accessControlService.canUpdateBugStatus(any(), any())).thenReturn(true);
    }

    @Test
    void updateBugStatus_acceptsJsonObjectViaPutAndPatch() throws Exception {
        Bug bug = new Bug();
        bug.setId(1L);
        bug.setTitle("UI glitch");
        bug.setStatus(BugStatus.IN_PROGRESS);

        when(bugService.updateBugStatus(1L, BugStatus.IN_PROGRESS)).thenReturn(bug);

        mockMvc.perform(put("/api/bugs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        bug.setStatus(BugStatus.FIXED);
        when(bugService.updateBugStatus(1L, BugStatus.FIXED)).thenReturn(bug);

        mockMvc.perform(patch("/api/bugs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FIXED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FIXED"));
    }

    @Test
    void updateBugStatus_acceptsStringBodyAndQueryParam() throws Exception {
        Bug bug = new Bug();
        bug.setId(1L);
        bug.setStatus(BugStatus.CLOSED);

        when(bugService.updateBugStatus(1L, BugStatus.CLOSED)).thenReturn(bug);

        mockMvc.perform(put("/api/bugs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("\"CLOSED\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(put("/api/bugs/1/status")
                        .param("status", "CLOSED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void updateBugStatus_returnsBadRequestForInvalidStatusAndNotFoundForMissingBug() throws Exception {
        mockMvc.perform(put("/api/bugs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest());

        when(bugService.updateBugStatus(99L, BugStatus.OPEN))
                .thenThrow(new ResourceNotFoundException("Bug not found with id: 99"));

        mockMvc.perform(put("/api/bugs/99/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OPEN\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getBugById_returnsNotFoundWhenMissing() throws Exception {
        when(bugService.getBugById(404L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/bugs/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateBug_updatesFieldsAndValidatesInput() throws Exception {
        Bug updated = new Bug();
        updated.setId(1L);
        updated.setTitle("Fixed API timeout");
        updated.setDescription("Increased pool size and fixed leak");
        updated.setCategory(BugCategory.BACKEND);
        updated.setPriority(Priority.HIGH);
        updated.setSeverity(Severity.MAJOR);

        when(bugService.updateBug(eq(1L), any(BugUpdateRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/bugs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Fixed API timeout\",\"description\":\"Increased pool size and fixed leak\",\"category\":\"BACKEND\",\"priority\":\"HIGH\",\"severity\":\"MAJOR\",\"projectId\":1,\"assignedToId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Fixed API timeout"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.severity").value("MAJOR"));

        mockMvc.perform(put("/api/bugs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"description\":\"Desc\"}"))
                .andExpect(status().isBadRequest());

        when(bugService.updateBug(eq(99L), any(BugUpdateRequest.class)))
                .thenThrow(new ResourceNotFoundException("Bug not found with id: 99"));

        mockMvc.perform(put("/api/bugs/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Title\",\"description\":\"Desc\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllBugs_supportsCombinedFiltersAndRejectsInvalidEnums() throws Exception {
        Bug bug = new Bug();
        bug.setId(1L);
        bug.setTitle("Login crash");
        bug.setStatus(BugStatus.OPEN);
        bug.setPriority(Priority.HIGH);
        bug.setSeverity(Severity.CRITICAL);

        when(bugService.filterBugs(null, null, null, null, null, null)).thenReturn(List.of(bug));
        when(bugService.filterBugs(BugStatus.OPEN, Priority.HIGH, null, 1L, null, null)).thenReturn(List.of(bug));

        mockMvc.perform(get("/api/bugs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));

        mockMvc.perform(get("/api/bugs")
                        .param("status", "OPEN")
                        .param("priority", "HIGH")
                        .param("projectId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].priority").value("HIGH"));

        mockMvc.perform(get("/api/bugs").param("status", "INVALID_STATUS"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/bugs").param("priority", "INVALID_PRIORITY"))
                .andExpect(status().isBadRequest());
    }
}
