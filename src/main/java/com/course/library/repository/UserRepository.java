package com.course.library.repository;

import com.course.library.model.User;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class UserRepository {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    public UserRepository() {
    }

    public UserRepository(EntityManager em) {
        this.em = em;
    }

    public User findById(Long id) {
        return em.find(User.class, id);
    }

    /** Returns null when no user has that name (getResultList avoids NoResultException). */
    public User findByUsername(String username) {
        List<User> rows = em.createQuery("SELECT u FROM User u WHERE u.username = :username", User.class)
                .setParameter("username", username)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<User> findAll() {
        return em.createQuery("SELECT u FROM User u ORDER BY u.username", User.class).getResultList();
    }

    public long count() {
        return em.createQuery("SELECT COUNT(u) FROM User u", Long.class).getSingleResult();
    }

    public void save(User user) {
        em.persist(user);
    }
}
