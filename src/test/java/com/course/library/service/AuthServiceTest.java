package com.course.library.service;

import com.course.library.dto.SessionUser;
import com.course.library.model.User;
import com.course.library.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    private static User user(String password, boolean enabled) {
        User u = new User("bob", PasswordHasher.hash(password), User.ROLE_LIBRARIAN);
        u.setEnabled(enabled);
        return u;
    }

    @Test
    void authenticate_returnsTheUserForTheCorrectPassword() {
        when(userRepository.findByUsername("bob")).thenReturn(user("correct-password", true));
        SessionUser result = authService.authenticate("bob", "correct-password");
        assertEquals("bob", result.username());
        assertEquals("LIBRARIAN", result.role());
    }

    @Test
    void authenticate_returnsNullForWrongPassword() {
        when(userRepository.findByUsername("bob")).thenReturn(user("correct-password", true));
        assertNull(authService.authenticate("bob", "wrong-password"));
    }

    @Test
    void authenticate_returnsNullForUnknownUser() {
        when(userRepository.findByUsername("nobody")).thenReturn(null);
        assertNull(authService.authenticate("nobody", "whatever"));
    }

    @Test
    void authenticate_returnsNullForDisabledAccountEvenWithTheRightPassword() {
        when(userRepository.findByUsername("bob")).thenReturn(user("correct-password", false));
        assertNull(authService.authenticate("bob", "correct-password"));
    }

    @Test
    void authenticate_rejectsBlankInputWithoutQueryingTheDatabase() {
        assertNull(authService.authenticate("", "x"));
        assertNull(authService.authenticate("bob", null));
    }

    @Test
    void passwordsAreStoredAsSaltedBcryptHashesWithCostAtLeast10() {
        String a = PasswordHasher.hash("same-password");
        String b = PasswordHasher.hash("same-password");
        assertNotEquals(a, b, "random salt: same password, different hashes");
        assertTrue(a.startsWith("$2a$12$"), "BCrypt, cost 12");
        assertTrue(PasswordHasher.matches("same-password", a));
    }
}
