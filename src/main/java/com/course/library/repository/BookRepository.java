package com.course.library.repository;

import com.course.library.dto.BookSummaryDTO;
import com.course.library.model.Book;
import com.course.library.model.CopyStatus;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class BookRepository {

    /** Projection shared by the catalogue queries: one row per book with its copy counts. */
    private static final String SUMMARY_SELECT =
            "SELECT new com.course.library.dto.BookSummaryDTO(b.id, b.title, b.author, b.isbn, "
            + "b.publicationYear, cat.id, cat.name, "
            + "(SELECT COUNT(c1) FROM Copy c1 WHERE c1.book = b AND c1.status <> :lost), "
            + "(SELECT COUNT(c2) FROM Copy c2 WHERE c2.book = b AND c2.status = :available)) "
            + "FROM Book b JOIN b.category cat ";

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    public BookRepository() {
    }

    public BookRepository(EntityManager em) {
        this.em = em;
    }

    public Book findById(Long id) {
        return em.find(Book.class, id);
    }

    public boolean existsByIsbn(String isbn) {
        return !em.createQuery("SELECT b.id FROM Book b WHERE b.isbn = :isbn", Long.class)
                .setParameter("isbn", isbn)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    /** Case-insensitive search on title or author. {@code pattern} is a LIKE pattern, e.g. "%patterns%". */
    public List<BookSummaryDTO> search(String pattern) {
        return em.createQuery(SUMMARY_SELECT
                        + "WHERE LOWER(b.title) LIKE :pattern OR LOWER(b.author) LIKE :pattern "
                        + "ORDER BY b.title", BookSummaryDTO.class)
                .setParameter("pattern", pattern)
                .setParameter("lost", CopyStatus.LOST)
                .setParameter("available", CopyStatus.AVAILABLE)
                .getResultList();
    }

    public List<BookSummaryDTO> searchInCategory(String pattern, Long categoryId) {
        return em.createQuery(SUMMARY_SELECT
                        + "WHERE cat.id = :categoryId "
                        + "AND (LOWER(b.title) LIKE :pattern OR LOWER(b.author) LIKE :pattern) "
                        + "ORDER BY b.title", BookSummaryDTO.class)
                .setParameter("pattern", pattern)
                .setParameter("categoryId", categoryId)
                .setParameter("lost", CopyStatus.LOST)
                .setParameter("available", CopyStatus.AVAILABLE)
                .getResultList();
    }

    public BookSummaryDTO findSummary(Long id) {
        List<BookSummaryDTO> rows = em.createQuery(SUMMARY_SELECT + "WHERE b.id = :id", BookSummaryDTO.class)
                .setParameter("id", id)
                .setParameter("lost", CopyStatus.LOST)
                .setParameter("available", CopyStatus.AVAILABLE)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public void save(Book book) {
        em.persist(book);
    }
}
