package com.course.library.support;

import com.course.library.dto.SessionUser;
import com.course.library.model.Book;
import com.course.library.model.Category;
import com.course.library.model.Copy;
import com.course.library.model.LoanPolicy;
import com.course.library.model.Member;
import com.course.library.model.User;
import com.course.library.repository.CopyRepository;
import com.course.library.repository.LoanPolicyRepository;
import com.course.library.repository.LoanRepository;
import com.course.library.repository.MemberRepository;
import com.course.library.service.LoanService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * Shared H2 test database (persistence unit "testPU", RESOURCE_LOCAL, in memory).
 *
 * <p>Outside the server there is no container to open and commit transactions, so tests do it
 * explicitly with {@link #inTransaction}. That mirrors what WildFly does around each
 * {@code @Transactional} service call: begin, run the method, commit, or roll back on exception.
 */
public final class TestDatabase {

    public static final SessionUser LIBRARIAN = new SessionUser(1L, "librarian", User.ROLE_LIBRARIAN);
    public static final SessionUser ADMIN = new SessionUser(2L, "admin", User.ROLE_ADMIN);

    private static EntityManagerFactory emf;
    private static Validator validator;
    private static final AtomicInteger SEQ = new AtomicInteger();

    private TestDatabase() {
    }

    public static synchronized EntityManagerFactory emf() {
        if (emf == null) {
            emf = Persistence.createEntityManagerFactory("testPU");
        }
        return emf;
    }

    public static synchronized Validator validator() {
        if (validator == null) {
            validator = Validation.buildDefaultValidatorFactory().getValidator();
        }
        return validator;
    }

    /** Runs {@code work} in its own EntityManager and transaction, like one container-managed call. */
    public static <T> T inTransaction(Function<EntityManager, T> work) {
        EntityManager em = emf().createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /** A LoanService whose repositories all share {@code em}, i.e. one transaction. */
    public static LoanService loanService(EntityManager em, Clock clock) {
        return new LoanService(new CopyRepository(em), new LoanRepository(em), new MemberRepository(em),
                new LoanPolicyRepository(em), validator(), clock);
    }

    public static LoanService loanService(EntityManager em) {
        return loanService(em, Clock.systemDefaultZone());
    }

    /** Deletes every row, children first, so each test starts from an empty database. */
    public static void clean() {
        inTransaction(em -> {
            for (String entity : new String[]{"Loan", "Copy", "Book", "Category", "Member", "LoanPolicy", "User"}) {
                em.createQuery("DELETE FROM " + entity).executeUpdate();
            }
            return null;
        });
    }

    // ---------- fixtures ----------

    public static Long newPolicy(int loanDays, int maxActiveLoans) {
        return inTransaction(em -> {
            LoanPolicy p = new LoanPolicy(loanDays, maxActiveLoans);
            em.persist(p);
            return p.getId();
        });
    }

    /** Creates a category, a book and {@code copies} copies; returns the ids of the copies. */
    public static Long[] newBookWithCopies(String title, String isbn, int copies) {
        return inTransaction(em -> {
            Category category = new Category("Cat-" + isbn);
            em.persist(category);
            Book book = new Book(title, "Some Author", isbn, 2020, category);
            em.persist(book);
            Long[] ids = new Long[copies];
            for (int i = 0; i < copies; i++) {
                Copy copy = new Copy(isbn + "-C" + (i + 1), book);
                em.persist(copy);
                em.flush();
                ids[i] = copy.getId();
            }
            return ids;
        });
    }

    public static Long newMember(String name) {
        return inTransaction(em -> {
            int n = SEQ.incrementAndGet();
            Member m = new Member("T-" + n, name, "member" + n + "@example.edu", LocalDate.now());
            em.persist(m);
            return m.getId();
        });
    }
}
