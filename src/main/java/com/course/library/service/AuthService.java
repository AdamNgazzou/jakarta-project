package com.course.library.service;

import com.course.library.dto.SessionUser;
import com.course.library.model.User;
import com.course.library.repository.UserRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

@Stateless
public class AuthService {

    /** Hash checked when the username does not exist, so a wrong username takes as long as a wrong password. */
    private static final String DUMMY_HASH = PasswordHasher.hash("no-such-user");

    @Inject
    private UserRepository userRepository;

    public AuthService() {
    }

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** @return the session view of the user, or null if the credentials are wrong or the account is disabled */
    public SessionUser authenticate(String username, String rawPassword) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isEmpty()) {
            return null;
        }
        User user = userRepository.findByUsername(username.trim());
        if (user == null) {
            PasswordHasher.matches(rawPassword, DUMMY_HASH);
            return null;
        }
        if (!PasswordHasher.matches(rawPassword, user.getPasswordHash()) || !Boolean.TRUE.equals(user.getEnabled())) {
            return null;
        }
        return SessionUser.from(user);
    }
}
