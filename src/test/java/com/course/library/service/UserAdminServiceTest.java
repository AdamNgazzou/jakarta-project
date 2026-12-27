package com.course.library.service;

import com.course.library.dto.UserForm;
import com.course.library.model.User;
import com.course.library.repository.UserRepository;
import com.course.library.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;

import static com.course.library.support.TestDatabase.ADMIN;
import static com.course.library.support.TestDatabase.LIBRARIAN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserAdminService service;

    @BeforeEach
    void setUp() {
        service = new UserAdminService(userRepository, TestDatabase.validator());
    }

    @Test
    void createdAccountStoresOnlyABcryptHash() {
        when(userRepository.findByUsername("newlib")).thenReturn(null);
        service.create(ADMIN, new UserForm("newlib", "a-long-password", "LIBRARIAN"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertNotEquals("a-long-password", saved.getValue().getPasswordHash());
        assertTrue(PasswordHasher.matches("a-long-password", saved.getValue().getPasswordHash()));
    }

    @Test
    void usernameAlreadyTakenIsAConflict() {
        when(userRepository.findByUsername("admin")).thenReturn(new User("admin", "x", "ADMIN"));
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.create(ADMIN, new UserForm("admin", "a-long-password", "ADMIN")));
        assertEquals("username", e.getField());
    }

    @Test
    void shortPasswordAndUnknownRoleAreRejected() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.create(ADMIN, new UserForm("newlib", "short", "SUPERUSER")));
        assertTrue(e.getFieldErrors().containsKey("password"));
        assertTrue(e.getFieldErrors().containsKey("role"));
    }

    @Test
    void librarianCannotManageAccounts() {
        assertThrows(ForbiddenException.class, () -> service.list(LIBRARIAN));
    }

    @Test
    void adminCannotDisableTheirOwnAccount() throws ReflectiveOperationException {
        User self = new User("admin", "x", "ADMIN");
        Field id = User.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(self, ADMIN.id());
        when(userRepository.findById(ADMIN.id())).thenReturn(self);

        assertThrows(ConflictException.class, () -> service.setEnabled(ADMIN, ADMIN.id(), false));
    }
}
