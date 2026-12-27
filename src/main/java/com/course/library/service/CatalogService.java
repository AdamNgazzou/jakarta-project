package com.course.library.service;

import com.course.library.dto.BookForm;
import com.course.library.dto.BookSummaryDTO;
import com.course.library.dto.CategoryDTO;
import com.course.library.dto.CategoryForm;
import com.course.library.dto.CopyDTO;
import com.course.library.dto.CopyForm;
import com.course.library.dto.SessionUser;
import com.course.library.model.Book;
import com.course.library.model.Category;
import com.course.library.model.Copy;
import com.course.library.repository.BookRepository;
import com.course.library.repository.CategoryRepository;
import com.course.library.repository.CopyRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Validator;

import java.util.List;

/** The catalogue: books, categories and copies. Searching is public; changes are admin-only. */
@Stateless
public class CatalogService {

    @Inject
    private BookRepository bookRepository;

    @Inject
    private CategoryRepository categoryRepository;

    @Inject
    private CopyRepository copyRepository;

    @Inject
    private Validator validator;

    public CatalogService() {
    }

    public CatalogService(BookRepository bookRepository, CategoryRepository categoryRepository,
                          CopyRepository copyRepository, Validator validator) {
        this.bookRepository = bookRepository;
        this.categoryRepository = categoryRepository;
        this.copyRepository = copyRepository;
        this.validator = validator;
    }

    // ---------- public ----------

    public List<BookSummaryDTO> search(String query, Long categoryId) {
        String pattern = Validations.likePattern(query);
        return categoryId == null
                ? bookRepository.search(pattern)
                : bookRepository.searchInCategory(pattern, categoryId);
    }

    public BookSummaryDTO getBook(Long id) {
        BookSummaryDTO book = id == null ? null : bookRepository.findSummary(id);
        if (book == null) {
            throw new NotFoundException("Book " + id + " does not exist");
        }
        return book;
    }

    public List<CopyDTO> copiesOf(Long bookId) {
        getBook(bookId);
        return copyRepository.findByBook(bookId);
    }

    public List<CategoryDTO> categories() {
        return categoryRepository.findAllWithBookCount();
    }

    // ---------- admin ----------

    @Transactional
    public CategoryDTO createCategory(SessionUser actor, CategoryForm form) {
        Authz.requireAdmin(actor);
        Validations.check(validator, form);
        String name = form.name().trim();
        if (categoryRepository.existsByName(name)) {
            throw new ConflictException("name", "Category \"" + name + "\" already exists");
        }
        Category category = new Category(name);
        categoryRepository.save(category);
        return new CategoryDTO(category.getId(), category.getName(), 0L);
    }

    @Transactional
    public BookSummaryDTO createBook(SessionUser actor, BookForm form) {
        Authz.requireAdmin(actor);
        Validations.check(validator, form);
        String isbn = normaliseIsbn(form.isbn());
        if (bookRepository.existsByIsbn(isbn)) {
            throw new ConflictException("isbn", "ISBN " + isbn + " is already taken");
        }
        Book book = new Book(form.title().trim(), form.author().trim(), isbn, form.publicationYear(),
                requireCategory(form.categoryId()));
        bookRepository.save(book);
        return new BookSummaryDTO(book.getId(), book.getTitle(), book.getAuthor(), book.getIsbn(),
                book.getPublicationYear(), book.getCategory().getId(), book.getCategory().getName(), 0L, 0L);
    }

    @Transactional
    public void updateBook(SessionUser actor, Long bookId, BookForm form) {
        Authz.requireAdmin(actor);
        Validations.check(validator, form);
        Book book = requireBook(bookId);
        String isbn = normaliseIsbn(form.isbn());
        if (!isbn.equals(book.getIsbn()) && bookRepository.existsByIsbn(isbn)) {
            throw new ConflictException("isbn", "ISBN " + isbn + " is already taken");
        }
        book.setTitle(form.title().trim());
        book.setAuthor(form.author().trim());
        book.setIsbn(isbn);
        book.setPublicationYear(form.publicationYear());
        book.setCategory(requireCategory(form.categoryId()));
    }

    @Transactional
    public CopyDTO addCopy(SessionUser actor, Long bookId, CopyForm form) {
        Authz.requireAdmin(actor);
        Validations.check(validator, form);
        Book book = requireBook(bookId);
        String barcode = form.barcode().trim().toUpperCase();
        if (copyRepository.existsByBarcode(barcode)) {
            throw new ConflictException("barcode", "Barcode " + barcode + " is already taken");
        }
        Copy copy = new Copy(barcode, book);
        copyRepository.save(copy);
        return new CopyDTO(copy.getId(), copy.getBarcode(), copy.getStatus(), book.getId(), book.getTitle(), null);
    }

    @Transactional
    public void markCopyLost(SessionUser actor, Long copyId) {
        Authz.requireAdmin(actor);
        if (copyRepository.markLostIfAvailable(copyId) == 0) {
            Copy copy = copyRepository.findById(copyId);
            if (copy == null) {
                throw new NotFoundException("Copy " + copyId + " does not exist");
            }
            throw new ConflictException("Copy " + copy.getBarcode() + " is " + copy.getStatus()
                    + "; only an available copy can be marked lost");
        }
    }

    private Book requireBook(Long bookId) {
        Book book = bookId == null ? null : bookRepository.findById(bookId);
        if (book == null) {
            throw new NotFoundException("Book " + bookId + " does not exist");
        }
        return book;
    }

    private Category requireCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId);
        if (category == null) {
            throw ValidationException.of("categoryId", "Choose an existing category");
        }
        return category;
    }

    private static String normaliseIsbn(String isbn) {
        return isbn.trim().replace("-", "").toUpperCase();
    }
}
