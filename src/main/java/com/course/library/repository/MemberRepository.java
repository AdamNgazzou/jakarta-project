package com.course.library.repository;

import com.course.library.dto.MemberDTO;
import com.course.library.model.Member;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class MemberRepository {

    private static final String SUMMARY_SELECT =
            "SELECT new com.course.library.dto.MemberDTO(m.id, m.memberNo, m.fullName, m.email, m.active, "
            + "m.registeredOn, (SELECT COUNT(l) FROM Loan l WHERE l.member = m AND l.returnedAt IS NULL)) "
            + "FROM Member m ";

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    public MemberRepository() {
    }

    public MemberRepository(EntityManager em) {
        this.em = em;
    }

    public Member findById(Long id) {
        return em.find(Member.class, id);
    }

    /**
     * Loads the member with a row lock (SELECT ... FOR UPDATE) held until the transaction ends.
     * Used by borrow so that two concurrent checkouts for the same member are serialised and
     * cannot both slip under the max-active-loans limit.
     */
    public Member findByIdForUpdate(Long id) {
        return em.find(Member.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    public Member findByMemberNo(String memberNo) {
        List<Member> rows = em.createQuery("SELECT m FROM Member m WHERE m.memberNo = :memberNo", Member.class)
                .setParameter("memberNo", memberNo)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public boolean existsByEmail(String email) {
        return !em.createQuery("SELECT m.id FROM Member m WHERE LOWER(m.email) = LOWER(:email)", Long.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public MemberDTO findSummary(Long id) {
        List<MemberDTO> rows = em.createQuery(SUMMARY_SELECT + "WHERE m.id = :id", MemberDTO.class)
                .setParameter("id", id)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Search by name, email or member number. {@code pattern} is a lower-case LIKE pattern. */
    public List<MemberDTO> search(String pattern) {
        return em.createQuery(SUMMARY_SELECT
                        + "WHERE LOWER(m.fullName) LIKE :pattern OR LOWER(m.email) LIKE :pattern "
                        + "OR LOWER(m.memberNo) LIKE :pattern ORDER BY m.fullName", MemberDTO.class)
                .setParameter("pattern", pattern)
                .setMaxResults(100)
                .getResultList();
    }

    public void save(Member member) {
        em.persist(member);
        // Flush now so the generated id is available to build the member number.
        em.flush();
    }
}
