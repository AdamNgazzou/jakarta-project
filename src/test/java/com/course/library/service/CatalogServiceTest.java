package com.course.library.service;

import com.course.library.dto.BookForm;
import com.course.library.dto.CopyForm;
import com.course.library.model.Book;
import com.course.library.model.Category;
import com.course.library.model.Copy;
import com.course.library.model.CopyStatus;
import com.course.library.repository.BookRepository;
import com.course.library.repository.CategoryRepository;
import com.course.library.repository.CopyRepository;
import com.course.library.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.course.library.support.TestDatabase.ADMIN;
import static com.course.library.support.TestDatabase.LIBRARIAN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock private BookRepository bookRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private CopyRepository copyRepository;

    private CatalogService service;

    @BeforeEach
    void setUp() {
        service = new CatalogService(bookRepository, categoryRepository, copyRepository, TestDatabase.validator());
    }

    @Test
    void onlyAdminsMayAddBooks() {
        BookForm form = new BookForm("Title", "Author", "9780201633610", 2000, 1L);
        assertThrows(ForbiddenException.class, () -> service.createBook(LIBRARIAN, form));
        assertThrows(NotAuthenticatedException.class, () -> service.createBook(null, form));
        verifyNoInteractions(bookRepository);
    }

    @Test
    void invalidBookFormReportsEveryBadField() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.createBook(ADMIN, new BookForm(" ", "", "abc", 3000, null)));
        assertEquals("Title is required", e.getFieldErrors().get("title"));
        assertEquals("Author is required", e.getFieldErrors().get("author"));
        assertEquals("ISBN must be 10 to 17 digits or dashes", e.getFieldErrors().get("isbn"));
        assertEquals("Year looks wrong", e.getFieldErrors().get("publicationYear"));
        assertEquals("Choose a category", e.getFieldErrors().get("categoryId"));
    }

    @Test
    void duplicateIsbnIsAConflictOnTheIsbnField() {
        when(bookRepository.existsByIsbn("9780201633610")).thenReturn(true);
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.createBook(ADMIN, new BookForm("T", "A", "978-0-201-63361-0", 1994, 1L)));
        assertEquals("isbn", e.getField());
        assertEquals(409, e.status());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void duplicateBarcodeIsAConflict() {
        when(bookRepository.findById(5L)).thenReturn(new Book("T", "A", "1234567890", 2000, new Category("C")));
        when(copyRepository.existsByBarcode("DP-1")).thenReturn(true);
        ConflictException e = assertThrows(ConflictException.class, () -> service.addCopy(ADMIN, 5L, new CopyForm("dp-1")));
        assertEquals("barcode", e.getField());
    }

    @Test
    void aCopyOnLoanCannotBeMarkedLost() {
        when(copyRepository.markLostIfAvailable(3L)).thenReturn(0);
        Copy onLoan = new Copy("DP-1", null);
        onLoan.setStatus(CopyStatus.ON_LOAN);
        when(copyRepository.findById(3L)).thenReturn(onLoan);
        assertThrows(ConflictException.class, () -> service.markCopyLost(ADMIN, 3L));
    }

    @Test
    void unknownBookIsNotFound() {
        when(bookRepository.findSummary(42L)).thenReturn(null);
        assertThrows(NotFoundException.class, () -> service.getBook(42L));
        assertThrows(NotFoundException.class, () -> service.getBook(null));
    }

    @Test
    void searchTextBecomesASafeLowerCaseLikePattern() {
        assertEquals("%patterns%", Validations.likePattern("  Patterns "));
        assertEquals("%", Validations.likePattern(null));
        assertEquals("%100%", Validations.likePattern("100%"), "user wildcards are stripped");
    }
}
