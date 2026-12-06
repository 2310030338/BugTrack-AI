package BugTrack.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import BugTrack.model.User;
import BugTrack.repository.UserRepository;

/**
 * Loads BugTrack users from MySQL by email for authentication and JWT verification.
 */
@Service
public class BugTrackUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public BugTrackUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        if (email == null || email.isBlank()) {
            throw new UsernameNotFoundException("Email must not be blank");
        }
        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
        return new BugTrackUserPrincipal(user);
    }
}
