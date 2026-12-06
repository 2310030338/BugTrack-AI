package BugTrack.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import BugTrack.config.AppConfig;
import BugTrack.controller.BugController;
import BugTrack.controller.CommentController;
import BugTrack.controller.ProjectController;
import BugTrack.controller.UserController;
import BugTrack.dto.ProjectRequest;
import BugTrack.model.Bug;
import BugTrack.model.BugStatus;
import BugTrack.model.Comment;
import BugTrack.model.Project;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.repository.BugRepository;
import BugTrack.repository.CommentRepository;
import BugTrack.repository.ProjectRepository;
import BugTrack.repository.UserRepository;
import BugTrack.service.BugService;
import BugTrack.service.CommentService;
import BugTrack.service.JwtService;
import BugTrack.service.ProjectService;
import BugTrack.service.UserService;

@WebMvcTest({UserController.class, ProjectController.class, BugController.class, CommentController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        BugTrackUserDetailsService.class,
        AccessControlService.class,
        AppConfig.class
})
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private ProjectRepository projectRepository;

    @MockitoBean
    private BugRepository bugRepository;

    @MockitoBean
    private CommentRepository commentRepository;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private BugService bugService;

    @MockitoBean
    private CommentService commentService;

    private User admin;
    private User teamLead;
    private User otherTeamLead;
    private User developer;
    private Project leadProject;
    private Project otherProject;
    private Bug assignedBug;
    private Bug unassignedBug;

    @BeforeEach
    void setUpFixtures() {
        admin = new User("Admin", "admin@example.com", "$2a$10$hash", Role.ADMIN);
        admin.setId(1L);

        teamLead = new User("Lead", "lead@example.com", "$2a$10$hash", Role.TEAM_LEAD);
        teamLead.setId(2L);

        otherTeamLead = new User("Other Lead", "otherlead@example.com", "$2a$10$hash", Role.TEAM_LEAD);
        otherTeamLead.setId(4L);

        developer = new User("Dev", "dev@example.com", "$2a$10$hash", Role.DEVELOPER);
        developer.setId(3L);

        leadProject = new Project("Owned Project", "Desc", teamLead);
        leadProject.setId(10L);

        otherProject = new Project("Other Project", "Desc", otherTeamLead);
        otherProject.setId(20L);

        assignedBug = new Bug();
        assignedBug.setId(100L);
        assignedBug.setTitle("Assigned bug");
        assignedBug.setDescription("Details");
        assignedBug.setStatus(BugStatus.OPEN);
        assignedBug.setProject(leadProject);
        assignedBug.setReportedBy(teamLead);
        assignedBug.setAssignedTo(developer);

        unassignedBug = new Bug();
        unassignedBug.setId(200L);
        unassignedBug.setTitle("Other bug");
        unassignedBug.setDescription("Details");
        unassignedBug.setStatus(BugStatus.OPEN);
        unassignedBug.setProject(otherProject);
        unassignedBug.setReportedBy(otherTeamLead);

        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(admin));
        when(userRepository.findByEmailIgnoreCase("lead@example.com")).thenReturn(Optional.of(teamLead));
        when(userRepository.findByEmailIgnoreCase("dev@example.com")).thenReturn(Optional.of(developer));

        when(projectRepository.findById(10L)).thenReturn(Optional.of(leadProject));
        when(projectRepository.findById(20L)).thenReturn(Optional.of(otherProject));

        when(bugRepository.findById(100L)).thenReturn(Optional.of(assignedBug));
        when(bugRepository.findById(200L)).thenReturn(Optional.of(unassignedBug));
    }

    @Test
    void unauthenticatedOrInvalidJwt_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/bugs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        JwtService expiredService = new JwtService(
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
                -1_000L);
        String expiredToken = expiredService.generateToken(admin);

        mockMvc.perform(get("/api/bugs")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void admin_hasFullAccessToUsersProjectsAndBugs() throws Exception {
        String adminToken = jwtService.generateToken(admin);

        when(userService.getAllUsers()).thenReturn(List.of(admin, teamLead, developer));
        when(projectService.createProject(any(ProjectRequest.class))).thenReturn(leadProject);
        when(bugService.filterBugs(null, null, null, null, null, null))
                .thenReturn(List.of(assignedBug, unassignedBug));

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Owned Project\",\"description\":\"Desc\",\"teamLeadId\":2}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/bugs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void teamLead_managesAssignedProjectsAndPermittedBugsOnly() throws Exception {
        String leadToken = jwtService.generateToken(teamLead);

        when(projectService.updateProject(eq(10L), any(ProjectRequest.class))).thenReturn(leadProject);
        when(userService.getUserById(3L)).thenReturn(Optional.of(developer));
        when(bugService.assignBug(100L, developer)).thenReturn(assignedBug);

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + leadToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + leadToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"description\":\"Desc\",\"teamLeadId\":2}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/projects/10")
                        .header("Authorization", "Bearer " + leadToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated\",\"description\":\"Desc\",\"teamLeadId\":2}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/projects/20")
                        .header("Authorization", "Bearer " + leadToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/bugs/100/assign/3")
                        .header("Authorization", "Bearer " + leadToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/bugs/200/assign/3")
                        .header("Authorization", "Bearer " + leadToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void developer_canViewUpdateStatusAndCommentOnlyOnAssignedBugs() throws Exception {
        String devToken = jwtService.generateToken(developer);

        when(bugService.filterBugs(null, null, null, null, 3L, null)).thenReturn(List.of(assignedBug));
        when(bugService.getBugById(100L)).thenReturn(Optional.of(assignedBug));
        when(bugService.updateBugStatus(100L, BugStatus.IN_PROGRESS)).thenReturn(assignedBug);
        when(commentService.createComment(100L, 3L, "Working on fix"))
                .thenReturn(new Comment("Working on fix", developer, assignedBug));

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/projects")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/bugs/100/assign/3")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/bugs")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(100));

        mockMvc.perform(get("/api/bugs/100")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/bugs/200")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/bugs/100/status")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/bugs/200/status")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/bugs/100/comments")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":3,\"content\":\"Working on fix\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/bugs/200/comments")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":3,\"content\":\"Should be denied\"}"))
                .andExpect(status().isForbidden());
    }
}
