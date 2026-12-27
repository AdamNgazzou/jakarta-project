package com.course.library.repository;

import com.course.library.model.Loan;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Stateless
public class LoanRepository {

    private static final String SELECT = "SELECT l FROM Loan l ";

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    public LoanRepository() {
    }

    public LoanRepository(EntityManager em) {
        this.em = em;
    }

    /**
     * Loads each loan together with its copy, the copy's book and the member, in the same
     * query, so LoanDTO can be built inside the transaction (no LazyInitializationException in
     * a JSP). An entity graph is the standard JPA way to do this; aliased JOIN FETCH is not
     * allowed in strict JPQL, which WildFly enforces.
     */
    private <T> TypedQuery<T> withDetails(TypedQuery<T> query) {
        EntityGraph<Loan> graph = em.createEntityGraph(Loan.class);
        graph.addAttributeNodes("member");
        graph.addSubgraph("copy").addAttributeNodes("book");
        return query.setHint("jakarta.persistence.loadgraph", graph);
    }

    public Loan findWithDetails(Long id) {
        List<Loan> rows = withDetails(em.createQuery(SELECT + "WHERE l.id = :id", Loan.class))
                .setParameter("id", id)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Loan findOpenByCopy(Long copyId) {
        List<Loan> rows = withDetails(em.createQuery(SELECT + "WHERE l.copy.id = :copyId AND l.returnedAt IS NULL", Loan.class))
                .setParameter("copyId", copyId)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<Loan> findByMember(Long memberId) {
        return withDetails(em.createQuery(SELECT + "WHERE l.member.id = :memberId ORDER BY l.borrowedAt DESC", Loan.class))
                .setParameter("memberId", memberId)
                .getResultList();
    }

    public List<Loan> findOverdue(LocalDate today) {
        return withDetails(em.createQuery(SELECT + "WHERE l.returnedAt IS NULL AND l.dueDate < :today ORDER BY l.dueDate", Loan.class))
                .setParameter("today", today)
                .getResultList();
    }

    public List<Loan> findRecent(int limit) {
        return withDetails(em.createQuery(SELECT + "ORDER BY l.borrowedAt DESC", Loan.class))
                .setMaxResults(limit)
                .getResultList();
    }

    public long countOpenByMember(Long memberId) {
        return em.createQuery("SELECT COUNT(l) FROM Loan l WHERE l.member.id = :memberId AND l.returnedAt IS NULL", Long.class)
                .setParameter("memberId", memberId)
                .getSingleResult();
    }

    public long countOpen() {
        return em.createQuery("SELECT COUNT(l) FROM Loan l WHERE l.returnedAt IS NULL", Long.class)
                .getSingleResult();
    }

    /**
     * THE HARD PART (return). Closes the loan only if it is still open.
     * A second return of the same loan, sequential (double submit) or concurrent
     * (two librarians), matches 0 rows and changes nothing. That is what makes
     * return idempotent.
     *
     * @return 1 if this call closed the loan, 0 if it was already closed (or does not exist)
     */
    public int closeIfOpen(Long loanId, LocalDateTime returnedAt, String returnedBy) {
        return em.createQuery(
                "UPDATE Loan l SET l.returnedAt = :returnedAt, l.returnedBy = :returnedBy, l.version = l.version + 1 "
                + "WHERE l.id = :id AND l.returnedAt IS NULL")
                .setParameter("returnedAt", returnedAt)
                .setParameter("returnedBy", returnedBy)
                .setParameter("id", loanId)
                .executeUpdate();
    }

    public void save(Loan loan) {
        em.persist(loan);
        em.flush();
    }
}
