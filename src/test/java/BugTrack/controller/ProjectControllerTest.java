package BugTrack.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

import BugTrack.dto.ProjectRequest;
import BugTrack.model.Project;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.security.AccessControlService;
import BugTrack.security.JwtAuthenticationFilter;
import BugTrack.security.SecurityConfig;
import BugTrack.service.JwtService;
import BugTrack.service.ProjectService;

@WebMvcTest(ProjectController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@WithMockUser(roles = "ADMIN")
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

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
        when(accessControlService.canAccessProject(any(), any())).thenReturn(true);
        when(accessControlService.canManageProject(any(), any(), any())).thenReturn(true);
    }

    @Test
    void projectCrudEndpointsWorkCleanly() throws Exception {
        User lead = new User("Lead", "lead@example.com", "$2a$10$hash", Role.TEAM_LEAD);
        lead.setId(5L);
        Project project = new Project("BugTrack AI", "Smart issue tracker", lead);
        project.setId(1L);

        when(projectService.createProject(any(ProjectRequest.class))).thenReturn(project);
        when(projectService.getAllProjects()).thenReturn(List.of(project));
        when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
        when(projectService.getProjectById(99L)).thenReturn(Optional.empty());
        when(projectService.updateProject(eq(1L), any(ProjectRequest.class))).thenReturn(project);
        doNothing().when(projectService).deleteProject(1L);

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"BugTrack AI\",\"description\":\"Smart issue tracker\",\"teamLeadId\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.teamLead.id").value(5))
                .andExpect(jsonPath("$.teamLead.password").doesNotExist());

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("BugTrack AI"));

        mockMvc.perform(get("/api/projects/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/projects/99"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"BugTrack AI\",\"description\":\"Smart issue tracker\",\"teamLeadId\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("BugTrack AI"));

        mockMvc.perform(delete("/api/projects/1"))
                .andExpect(status().isOk())
                .andExpect(content().string("Project deleted successfully"));
    }
}
