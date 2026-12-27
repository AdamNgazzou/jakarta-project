package com.course.library.service;

import com.course.library.dto.MemberDTO;
import com.course.library.dto.MemberForm;
import com.course.library.dto.SessionUser;
import com.course.library.model.Member;
import com.course.library.repository.MemberRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Stateless
public class MemberService {

    @Inject
    private MemberRepository memberRepository;

    @Inject
    private Validator validator;

    private Clock clock = Clock.systemDefaultZone();

    public MemberService() {
    }

    public MemberService(MemberRepository memberRepository, Validator validator, Clock clock) {
        this.memberRepository = memberRepository;
        this.validator = validator;
        this.clock = clock;
    }

    /** Registers a member and gives them a number of the form M-00042 (built from the generated id). */
    @Transactional
    public MemberDTO register(SessionUser actor, MemberForm form) {
        Authz.requireStaff(actor);
        Validations.check(validator, form);
        String email = form.email().trim().toLowerCase();
        if (memberRepository.existsByEmail(email)) {
            throw new ConflictException("email", "Email " + email + " is already registered");
        }
        // Temporary unique number; replaced once the database has assigned the id.
        String tmp = "TMP-" + UUID.randomUUID().toString().substring(0, 12);
        Member member = new Member(tmp, form.fullName().trim(), email, LocalDate.now(clock));
        memberRepository.save(member);
        member.setMemberNo(String.format("M-%05d", member.getId()));
        return new MemberDTO(member.getId(), member.getMemberNo(), member.getFullName(), member.getEmail(),
                member.getActive(), member.getRegisteredOn(), 0L);
    }

    public List<MemberDTO> search(SessionUser actor, String query) {
        Authz.requireStaff(actor);
        return memberRepository.search(Validations.likePattern(query));
    }

    public MemberDTO get(SessionUser actor, Long id) {
        Authz.requireStaff(actor);
        MemberDTO member = id == null ? null : memberRepository.findSummary(id);
        if (member == null) {
            throw new NotFoundException("Member " + id + " does not exist");
        }
        return member;
    }

    public MemberDTO findByMemberNo(SessionUser actor, String memberNo) {
        Authz.requireStaff(actor);
        if (memberNo == null || memberNo.isBlank()) {
            throw ValidationException.of("memberNo", "Type a member number");
        }
        Member member = memberRepository.findByMemberNo(memberNo.trim().toUpperCase());
        if (member == null) {
            throw new NotFoundException("No member has number " + memberNo.trim());
        }
        return memberRepository.findSummary(member.getId());
    }

    /** Deactivated members keep their history but cannot borrow. Admin only. */
    @Transactional
    public void setActive(SessionUser actor, Long id, boolean active) {
        Authz.requireAdmin(actor);
        Member member = id == null ? null : memberRepository.findById(id);
        if (member == null) {
            throw new NotFoundException("Member " + id + " does not exist");
        }
        member.setActive(active);
    }
}
