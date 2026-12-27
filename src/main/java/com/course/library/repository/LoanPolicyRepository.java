package com.course.library.repository;

import com.course.library.model.LoanPolicy;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class LoanPolicyRepository {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    public LoanPolicyRepository() {
    }

    public LoanPolicyRepository(EntityManager em) {
        this.em = em;
    }

    /** The single policy row, or null if none has been created yet. */
    public LoanPolicy findCurrent() {
        List<LoanPolicy> rows = em.createQuery("SELECT p FROM LoanPolicy p ORDER BY p.id", LoanPolicy.class)
                .setMaxResults(1)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public void save(LoanPolicy policy) {
        em.persist(policy);
    }
}
