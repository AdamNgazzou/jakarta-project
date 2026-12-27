package com.course.library.repository;

import com.course.library.dto.CategoryDTO;
import com.course.library.model.Category;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class CategoryRepository {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    public CategoryRepository() {
    }

    /** Used by integration tests, which supply their own RESOURCE_LOCAL EntityManager. */
    public CategoryRepository(EntityManager em) {
        this.em = em;
    }

    public Category findById(Long id) {
        return em.find(Category.class, id);
    }

    public boolean existsByName(String name) {
        return !em.createQuery("SELECT c.id FROM Category c WHERE LOWER(c.name) = LOWER(:name)", Long.class)
                .setParameter("name", name)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public List<CategoryDTO> findAllWithBookCount() {
        return em.createQuery(
                "SELECT new com.course.library.dto.CategoryDTO(c.id, c.name, COUNT(b)) "
                + "FROM Category c LEFT JOIN c.books b GROUP BY c.id, c.name ORDER BY c.name",
                CategoryDTO.class).getResultList();
    }

    public void save(Category category) {
        em.persist(category);
    }
}
