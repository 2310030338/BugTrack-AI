package BugTrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import BugTrack.dto.AuthResponse;
import BugTrack.dto.LoginRequest;
import BugTrack.dto.RegisterRequest;
import BugTrack.dto.UserCreateRequest;
import BugTrack.exception.DuplicateResourceException;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_createsDeveloperAndIgnoresSuppliedAdminOrTeamLeadRole() {
        User saved = new User("Alice", "alice@example.com", "$2a$10$hash", Role.DEVELOPER);
        saved.setId(1L);

        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(saved);
        when(jwtService.generateToken(saved)).thenReturn("jwt-token-123");
        when(jwtService.getExpirationMs()).thenReturn(86_400_000L);

        AuthResponse adminAttempt = authService.register(
                new RegisterRequest("Alice", "alice@example.com", "Password123", Role.ADMIN));
        AuthResponse leadAttempt = authService.register(
                new RegisterRequest("Alice", "alice@example.com", "Password123", Role.TEAM_LEAD));
        AuthResponse defaultAttempt = authService.register(
                new RegisterRequest("Alice", "alice@example.com", "Password123"));

        ArgumentCaptor<UserCreateRequest> captor = ArgumentCaptor.forClass(UserCreateRequest.class);
        verify(userService, org.mockito.Mockito.times(3)).createUser(captor.capture());
        for (UserCreateRequest captured : captor.getAllValues()) {
            assertEquals(Role.DEVELOPER, captured.getRole());
        }

        assertEquals("jwt-token-123", adminAttempt.getToken());
        assertEquals("Bearer", adminAttempt.getTokenType());
        assertEquals(1L, adminAttempt.getUser().getId());
        assertEquals("alice@example.com", adminAttempt.getUser().getEmail());
        assertEquals(Role.DEVELOPER, adminAttempt.getUser().getRole());
        assertEquals(Role.DEVELOPER, leadAttempt.getUser().getRole());
        assertEquals(Role.DEVELOPER, defaultAttempt.getUser().getRole());
    }

    @Test
    void register_propagatesDuplicateEmailError() {
        when(userService.createUser(any(UserCreateRequest.class)))
                .thenThrow(new DuplicateResourceException("Email is already registered: alice@example.com"));

        assertThrows(DuplicateResourceException.class, () -> authService.register(
                new RegisterRequest("Alice", "alice@example.com", "Password123", Role.DEVELOPER)));
    }

    @Test
    void login_authenticatesAndReturnsJwt() {
        User user = new User("Alice", "alice@example.com", "$2a$10$hash", Role.ADMIN);
        user.setId(1L);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken("alice@example.com", null));
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("login-jwt");
        when(jwtService.getExpirationMs()).thenReturn(86_400_000L);

        AuthResponse response = authService.login(new LoginRequest("Alice@Example.com", "Password123"));

        assertEquals("login-jwt", response.getToken());
        assertEquals("alice@example.com", response.getUser().getEmail());
        assertEquals(Role.ADMIN, response.getUser().getRole());
    }

    @Test
    void login_throwsBadCredentialsWhenPasswordInvalid() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("alice@example.com", "wrongPass")));
        assertNull(null);
    }
}
