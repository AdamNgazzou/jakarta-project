package com.course.library.repository;

import com.course.library.dto.CopyDTO;
import com.course.library.model.Copy;
import com.course.library.model.CopyStatus;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class CopyRepository {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    public CopyRepository() {
    }

    public CopyRepository(EntityManager em) {
        this.em = em;
    }

    public Copy findById(Long id) {
        return em.find(Copy.class, id);
    }

    public Copy findByBarcode(String barcode) {
        List<Copy> rows = em.createQuery("SELECT c FROM Copy c WHERE c.barcode = :barcode", Copy.class)
                .setParameter("barcode", barcode)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    public boolean existsByBarcode(String barcode) {
        return findByBarcode(barcode) != null;
    }

    /** Copies of one book, with the due date of the open loan when the copy is out. */
    public List<CopyDTO> findByBook(Long bookId) {
        return em.createQuery(
                "SELECT new com.course.library.dto.CopyDTO(c.id, c.barcode, c.status, b.id, b.title, "
                + "(SELECT l.dueDate FROM Loan l WHERE l.copy = c AND l.returnedAt IS NULL)) "
                + "FROM Copy c JOIN c.book b WHERE b.id = :bookId ORDER BY c.barcode", CopyDTO.class)
                .setParameter("bookId", bookId)
                .getResultList();
    }

    /**
     * THE HARD PART (borrow). Claims the copy only if it is still AVAILABLE.
     * The availability test and the write are one SQL statement, so two concurrent
     * borrowers can never both succeed: the database serialises the two UPDATEs on the
     * row, and the second one finds status = ON_LOAN and matches 0 rows.
     *
     * @return 1 if this transaction now owns the copy, 0 if it was not available (or does not exist)
     */
    public int markOnLoanIfAvailable(Long copyId) {
        return em.createQuery(
                "UPDATE Copy c SET c.status = :onLoan, c.version = c.version + 1 "
                + "WHERE c.id = :id AND c.status = :available")
                .setParameter("onLoan", CopyStatus.ON_LOAN)
                .setParameter("available", CopyStatus.AVAILABLE)
                .setParameter("id", copyId)
                .executeUpdate();
    }

    /** Puts a copy back on the shelf. Only moves ON_LOAN to AVAILABLE, never touches a LOST copy. */
    public int markAvailableIfOnLoan(Long copyId) {
        return em.createQuery(
                "UPDATE Copy c SET c.status = :available, c.version = c.version + 1 "
                + "WHERE c.id = :id AND c.status = :onLoan")
                .setParameter("available", CopyStatus.AVAILABLE)
                .setParameter("onLoan", CopyStatus.ON_LOAN)
                .setParameter("id", copyId)
                .executeUpdate();
    }

    /** Marks an available copy as lost. A copy on loan must be returned first. */
    public int markLostIfAvailable(Long copyId) {
        return em.createQuery(
                "UPDATE Copy c SET c.status = :lost, c.version = c.version + 1 "
                + "WHERE c.id = :id AND c.status = :available")
                .setParameter("lost", CopyStatus.LOST)
                .setParameter("available", CopyStatus.AVAILABLE)
                .setParameter("id", copyId)
                .executeUpdate();
    }

    public void save(Copy copy) {
        em.persist(copy);
    }
}
