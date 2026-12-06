package BugTrack.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import BugTrack.dto.AuthResponse;
import BugTrack.dto.LoginRequest;
import BugTrack.dto.RegisterRequest;
import BugTrack.dto.UserCreateRequest;
import BugTrack.dto.UserResponse;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.repository.UserRepository;

/**
 * Handles user registration and credential authentication with JWT issuance.
 */
@Service
public class AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserService userService,
            UserRepository userRepository,
            JwtService jwtService,
            AuthenticationManager authenticationManager) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponse register(RegisterRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Registration request must not be null");
        }
        User savedUser = userService.createUser(new UserCreateRequest(
                request.getFullName(),
                request.getEmail(),
                request.getPassword(),
                Role.DEVELOPER));

        String token = jwtService.generateToken(savedUser);
        return new AuthResponse(token, jwtService.getExpirationMs(), UserResponse.from(savedUser));
    }

    public AuthResponse login(LoginRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Login request must not be null");
        }
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword()));

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, jwtService.getExpirationMs(), UserResponse.from(user));
    }
}
