package com.course.library.service;

import com.course.library.dto.MemberDTO;
import com.course.library.dto.MemberForm;
import com.course.library.model.Member;
import com.course.library.repository.MemberRepository;
import com.course.library.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.Clock;

import static com.course.library.support.TestDatabase.LIBRARIAN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    private MemberService service;

    @BeforeEach
    void setUp() {
        service = new MemberService(memberRepository, TestDatabase.validator(), Clock.systemDefaultZone());
    }

    @Test
    void registerNormalisesTheEmailAndNumbersTheMemberFromTheId() {
        when(memberRepository.existsByEmail("sara@example.edu")).thenReturn(false);
        doAnswer(inv -> { setId(inv.getArgument(0), 42L); return null; }).when(memberRepository).save(any(Member.class));

        MemberDTO dto = service.register(LIBRARIAN, new MemberForm(" Sara Ben Ali ", "Sara@Example.edu"));

        assertEquals("M-00042", dto.memberNo());
        assertEquals("sara@example.edu", dto.email());
        assertEquals("Sara Ben Ali", dto.fullName());
    }

    @Test
    void emailAlreadyRegisteredIsAConflict() {
        when(memberRepository.existsByEmail("sara@example.edu")).thenReturn(true);
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.register(LIBRARIAN, new MemberForm("Sara", "sara@example.edu")));
        assertEquals("email", e.getField());
        verify(memberRepository, never()).save(any());
    }

    @Test
    void invalidEmailIsAFieldError() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.register(LIBRARIAN, new MemberForm("Sara", "not-an-email")));
        assertEquals("Email is not valid", e.getFieldErrors().get("email"));
    }

    @Test
    void onlyAdminsMayDeactivateMembers() {
        assertThrows(ForbiddenException.class, () -> service.setActive(LIBRARIAN, 1L, false));
    }

    @Test
    void anonymousCannotSearchMembers() {
        assertThrows(NotAuthenticatedException.class, () -> service.search(null, "sara"));
    }

    private static void setId(Member member, Long id) throws ReflectiveOperationException {
        Field f = Member.class.getDeclaredField("id");
        f.setAccessible(true);
        f.set(member, id);
    }
}
