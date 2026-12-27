package com.course.library.repository;

import com.course.library.dto.BookSummaryDTO;
import com.course.library.model.Book;
import com.course.library.model.Category;
import com.course.library.model.Copy;
import com.course.library.model.CopyStatus;
import com.course.library.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.course.library.support.TestDatabase.inTransaction;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real JPQL against H2: catalogue search and the copy counts shown to visitors. */
class BookRepositoryIT {

    private Long softwareId;

    @BeforeEach
    void setUp() {
        TestDatabase.clean();
        softwareId = inTransaction(em -> {
            Category software = new Category("Software");
            Category maths = new Category("Maths");
            em.persist(software);
            em.persist(maths);
            Book patterns = new Book("Design Patterns", "Erich Gamma", "9780201633610", 1994, software);
            Book peaa = new Book("Patterns of Enterprise Application Architecture", "Martin Fowler", "9780321127426", 2002, software);
            Book algorithms = new Book("Introduction to Algorithms", "Thomas Cormen", "9780262046305", 2022, maths);
            em.persist(patterns);
            em.persist(peaa);
            em.persist(algorithms);
            em.persist(new Copy("DP-1", patterns));
            em.persist(new Copy("DP-2", patterns));
            Copy lost = new Copy("DP-3", patterns);
            lost.setStatus(CopyStatus.LOST);
            em.persist(lost);
            Copy out = new Copy("DP-4", patterns);
            out.setStatus(CopyStatus.ON_LOAN);
            em.persist(out);
            return software.getId();
        });
    }

    @Test
    void searchMatchesTitleCaseInsensitively() {
        List<BookSummaryDTO> rows = inTransaction(em -> new BookRepository(em).search("%patterns%"));
        assertEquals(List.of("Design Patterns", "Patterns of Enterprise Application Architecture"),
                rows.stream().map(BookSummaryDTO::title).toList());
    }

    @Test
    void searchMatchesAuthor() {
        List<BookSummaryDTO> rows = inTransaction(em -> new BookRepository(em).search("%fowler%"));
        assertEquals(1, rows.size());
        assertEquals("Martin Fowler", rows.get(0).author());
    }

    @Test
    void searchInCategoryFiltersByCategory() {
        List<BookSummaryDTO> rows = inTransaction(em -> new BookRepository(em).searchInCategory("%", softwareId));
        assertEquals(2, rows.size());
        assertTrue(rows.stream().allMatch(b -> b.category().equals("Software")));
    }

    @Test
    void copyCountsIgnoreLostCopiesAndCountOnlyAvailableOnes() {
        BookSummaryDTO patterns = inTransaction(em -> new BookRepository(em).search("%design%")).get(0);
        assertEquals(3L, patterns.totalCopies(), "4 copies, one lost");
        assertEquals(2L, patterns.availableCopies(), "one lost, one on loan");
    }

    @Test
    void searchTextIsAParameterNotSql() {
        // A classic injection attempt is just text that matches nothing.
        List<BookSummaryDTO> rows = inTransaction(em -> new BookRepository(em).search("%' or '1'='1%"));
        assertTrue(rows.isEmpty());
    }
}
