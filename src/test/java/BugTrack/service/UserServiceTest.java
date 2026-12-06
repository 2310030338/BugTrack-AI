package BugTrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import BugTrack.dto.UserCreateRequest;
import BugTrack.dto.UserUpdateRequest;
import BugTrack.exception.DuplicateResourceException;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks
    private UserService userService;

    @Test
    void createUser_hashesPasswordAndNormalizesEmail() {
        UserCreateRequest request = new UserCreateRequest("Alice Smith", "Alice@Example.com", "plainPass123", Role.DEVELOPER);

        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User created = userService.createUser(request);

        assertEquals("Alice Smith", created.getFullName());
        assertEquals("alice@example.com", created.getEmail());
        assertNotEquals("plainPass123", created.getPassword());
        assertTrue(passwordEncoder.matches("plainPass123", created.getPassword()));
        assertEquals(Role.DEVELOPER, created.getRole());
    }

    @Test
    void createUser_throwsOnDuplicateEmail() {
        UserCreateRequest request = new UserCreateRequest("Alice", "alice@example.com", "plainPass123", Role.ADMIN);
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.createUser(request));
    }

    @Test
    void updateUser_preservesPasswordWhenOmittedAndChecksDuplicateEmail() {
        User existing = new User("Alice", "alice@example.com", "$2a$10$existingHash", Role.DEVELOPER);
        existing.setId(1L);

        User other = new User("Bob", "bob@example.com", "$2a$10$otherHash", Role.TEAM_LEAD);
        other.setId(2L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByEmailIgnoreCase("bob@example.com")).thenReturn(Optional.of(other));

        UserUpdateRequest duplicateReq = new UserUpdateRequest("Alice Updated", "bob@example.com", null, Role.TEAM_LEAD);
        assertThrows(DuplicateResourceException.class, () -> userService.updateUser(1L, duplicateReq));

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserUpdateRequest validReq = new UserUpdateRequest("Alice Updated", "alice@example.com", null, Role.TEAM_LEAD);
        User updated = userService.updateUser(1L, validReq);

        assertEquals("Alice Updated", updated.getFullName());
        assertEquals("$2a$10$existingHash", updated.getPassword());
        assertEquals(Role.TEAM_LEAD, updated.getRole());
    }

    @Test
    void deleteUser_throwsWhenMissingAndDeletesWhenPresent() {
        when(userRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> userService.deleteUser(99L));

        when(userRepository.existsById(1L)).thenReturn(true);
        userService.deleteUser(1L);
        verify(userRepository).deleteById(1L);
    }
}
