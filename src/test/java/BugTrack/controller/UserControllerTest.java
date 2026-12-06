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

import BugTrack.dto.UserCreateRequest;
import BugTrack.dto.UserUpdateRequest;
import BugTrack.exception.DuplicateResourceException;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.security.JwtAuthenticationFilter;
import BugTrack.security.SecurityConfig;
import BugTrack.service.JwtService;
import BugTrack.service.UserService;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@WithMockUser(roles = "ADMIN")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @Test
    void createUser_returnsCreatedWithoutPassword() throws Exception {
        User user = new User("Alice", "alice@example.com", "$2a$10$hashed", Role.DEVELOPER);
        user.setId(1L);

        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(user);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Alice\",\"email\":\"alice@example.com\",\"password\":\"secret123\",\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void createUser_returnsConflictOnDuplicateEmail() throws Exception {
        when(userService.createUser(any(UserCreateRequest.class)))
                .thenThrow(new DuplicateResourceException("Email is already registered: alice@example.com"));

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Alice\",\"email\":\"alice@example.com\",\"password\":\"secret123\",\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void getAllAndGetByIdAndUpdateAndDelete() throws Exception {
        User user = new User("Alice", "alice@example.com", "$2a$10$hashed", Role.TEAM_LEAD);
        user.setId(1L);

        when(userService.getAllUsers()).thenReturn(List.of(user));
        when(userService.getUserById(1L)).thenReturn(Optional.of(user));
        when(userService.getUserById(99L)).thenReturn(Optional.empty());
        when(userService.updateUser(eq(1L), any(UserUpdateRequest.class))).thenReturn(user);
        doNothing().when(userService).deleteUser(1L);

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("alice@example.com"))
                .andExpect(jsonPath("$[0].password").doesNotExist());

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/users/99"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Alice\",\"email\":\"alice@example.com\",\"role\":\"TEAM_LEAD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("TEAM_LEAD"));

        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(content().string("User deleted successfully"));
    }
}
