package BugTrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.security.BugTrackUserPrincipal;

class JwtServiceTest {

    private static final String TEST_SECRET = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test
    void generateAndValidateToken_succeedsForValidUser() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        User user = new User("Alice", "alice@example.com", "hashed", Role.TEAM_LEAD);
        user.setId(7L);

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertEquals("alice@example.com", jwtService.extractEmail(token));
        assertEquals(7L, jwtService.extractUserId(token));
        assertEquals("TEAM_LEAD", jwtService.extractRole(token));
        assertTrue(jwtService.isTokenValid(token));
        assertTrue(jwtService.isTokenValid(token, new BugTrackUserPrincipal(user)));
    }

    @Test
    void isTokenValid_returnsFalseForExpiredOrTamperedOrMalformedToken() {
        JwtService expiredJwtService = new JwtService(TEST_SECRET, -1_000L);
        User user = new User("Bob", "bob@example.com", "hashed", Role.DEVELOPER);
        user.setId(2L);

        String expiredToken = expiredJwtService.generateToken(user);
        assertFalse(expiredJwtService.isTokenValid(expiredToken));
        assertFalse(expiredJwtService.isTokenValid(expiredToken, new BugTrackUserPrincipal(user)));

        JwtService validJwtService = new JwtService(TEST_SECRET, 60_000L);
        String validToken = validJwtService.generateToken(user);
        String tamperedToken = validToken.substring(0, validToken.length() - 4) + "xxxx";

        assertFalse(validJwtService.isTokenValid(tamperedToken));
        assertFalse(validJwtService.isTokenValid("not-a-jwt"));
    }
}
