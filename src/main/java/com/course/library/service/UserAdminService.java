package com.course.library.service;

import com.course.library.dto.SessionUser;
import com.course.library.dto.UserDTO;
import com.course.library.dto.UserForm;
import com.course.library.model.User;
import com.course.library.repository.UserRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Validator;

import java.util.List;

/** Staff accounts. Admin only. */
@Stateless
public class UserAdminService {

    @Inject
    private UserRepository userRepository;

    @Inject
    private Validator validator;

    public UserAdminService() {
    }

    public UserAdminService(UserRepository userRepository, Validator validator) {
        this.userRepository = userRepository;
        this.validator = validator;
    }

    public List<UserDTO> list(SessionUser actor) {
        Authz.requireAdmin(actor);
        return userRepository.findAll().stream()
                .map(u -> new UserDTO(u.getId(), u.getUsername(), u.getRole(), u.getEnabled()))
                .toList();
    }

    @Transactional
    public UserDTO create(SessionUser actor, UserForm form) {
        Authz.requireAdmin(actor);
        Validations.check(validator, form);
        String username = form.username().trim();
        if (userRepository.findByUsername(username) != null) {
            throw new ConflictException("username", "Username " + username + " is already taken");
        }
        User user = new User(username, PasswordHasher.hash(form.password()), form.role());
        userRepository.save(user);
        return new UserDTO(user.getId(), user.getUsername(), user.getRole(), user.getEnabled());
    }

    @Transactional
    public void setEnabled(SessionUser actor, Long userId, boolean enabled) {
        Authz.requireAdmin(actor);
        User user = userId == null ? null : userRepository.findById(userId);
        if (user == null) {
            throw new NotFoundException("User " + userId + " does not exist");
        }
        if (!enabled && user.getId().equals(actor.id())) {
            throw new ConflictException("You cannot disable your own account");
        }
        user.setEnabled(enabled);
    }
}
