package BugTrack.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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

import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.Comment;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.security.AccessControlService;
import BugTrack.security.JwtAuthenticationFilter;
import BugTrack.security.SecurityConfig;
import BugTrack.service.CommentService;
import BugTrack.service.JwtService;

@WebMvcTest(CommentController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@WithMockUser(roles = "ADMIN")
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentService commentService;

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
        when(accessControlService.canAccessBugComments(any(), any())).thenReturn(true);
        when(accessControlService.canCreateCommentOnBug(any(), any(), any())).thenReturn(true);
        when(accessControlService.canDeleteComment(any(), any())).thenReturn(true);
    }

    @Test
    void createCommentForBug_returnsCreated() throws Exception {
        Bug bug = new Bug();
        bug.setId(1L);
        User user = new User("Dev", "dev@example.com", "secret", Role.DEVELOPER);
        user.setId(2L);
        Comment saved = new Comment("Fixed null check", user, bug);
        saved.setId(10L);

        when(commentService.createComment(1L, 2L, "Fixed null check")).thenReturn(saved);

        mockMvc.perform(post("/api/bugs/1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":2,\"content\":\"Fixed null check\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.content").value("Fixed null check"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void getCommentsByBugId_returnsCommentsList() throws Exception {
        Bug bug = new Bug();
        bug.setId(1L);
        User user = new User("Dev", "dev@example.com", "secret", Role.DEVELOPER);
        Comment c1 = new Comment("Looks good", user, bug);
        c1.setId(11L);

        when(commentService.getCommentsByBugId(1L)).thenReturn(List.of(c1));

        mockMvc.perform(get("/api/bugs/1/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].content").value("Looks good"));
    }

    @Test
    void deleteComment_deletesOrReturnsNotFound() throws Exception {
        doNothing().when(commentService).deleteComment(11L);

        mockMvc.perform(delete("/api/comments/11"))
                .andExpect(status().isOk())
                .andExpect(content().string("Comment deleted successfully"));

        doThrow(new ResourceNotFoundException("Comment not found with id: 99"))
                .when(commentService).deleteComment(99L);

        mockMvc.perform(delete("/api/comments/99"))
                .andExpect(status().isNotFound());
    }
}
