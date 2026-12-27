package com.course.library.service;

import com.course.library.model.Book;
import com.course.library.model.Category;
import com.course.library.model.Copy;
import com.course.library.model.LoanPolicy;
import com.course.library.model.Member;
import com.course.library.model.User;
import com.course.library.repository.BookRepository;
import com.course.library.repository.CategoryRepository;
import com.course.library.repository.CopyRepository;
import com.course.library.repository.LoanPolicyRepository;
import com.course.library.repository.MemberRepository;
import com.course.library.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.logging.Logger;

/**
 * Creates the first data when the application starts on an empty database.
 *
 * <p>{@code @Singleton @Startup}: this must run exactly once per application start, before the
 * first request, and there must be only one instance so two seeders can never race each other.
 * It is code rather than {@code import.sql} because passwords must be BCrypt-hashed at runtime.
 *
 * <ul>
 *   <li>{@code LIBRARY_SEED_DEMO=true}: demo catalogue, members and the two test accounts
 *       (development only, see README).</li>
 *   <li>{@code LIBRARY_ADMIN_USERNAME} + {@code LIBRARY_ADMIN_PASSWORD}: creates one admin account
 *       if no user exists yet (production bootstrap; nothing secret is stored in the code).</li>
 * </ul>
 * Settings are read from environment variables or, as a fallback, JVM system properties.
 */
@Singleton
@Startup
public class DemoDataSeeder {

    private static final Logger LOG = Logger.getLogger(DemoDataSeeder.class.getName());

    static final String DEMO_LIBRARIAN = "librarian";
    static final String DEMO_LIBRARIAN_PASSWORD = "librarian-test-pw";
    static final String DEMO_ADMIN = "admin";
    static final String DEMO_ADMIN_PASSWORD = "admin-test-pw";

    @Inject private UserRepository userRepository;
    @Inject private CategoryRepository categoryRepository;
    @Inject private BookRepository bookRepository;
    @Inject private CopyRepository copyRepository;
    @Inject private MemberRepository memberRepository;
    @Inject private LoanPolicyRepository policyRepository;

    @PostConstruct
    @Transactional
    public void seed() {
        if (userRepository.count() > 0) {
            LOG.info("Users already exist: seeding skipped");
            return;
        }
        if (policyRepository.findCurrent() == null) {
            policyRepository.save(new LoanPolicy(LoanPolicy.DEFAULT_LOAN_DAYS, LoanPolicy.DEFAULT_MAX_ACTIVE_LOANS));
        }

        String adminUser = setting("LIBRARY_ADMIN_USERNAME");
        String adminPassword = setting("LIBRARY_ADMIN_PASSWORD");
        if (adminUser != null && adminPassword != null) {
            userRepository.save(new User(adminUser, PasswordHasher.hash(adminPassword), User.ROLE_ADMIN));
            LOG.info("Bootstrap admin account created: " + adminUser);
        }

        if ("true".equalsIgnoreCase(setting("LIBRARY_SEED_DEMO"))) {
            seedDemoData();
            LOG.warning("DEMO DATA loaded with TEST accounts (librarian / admin). Never enable LIBRARY_SEED_DEMO in production.");
        }
    }

    private void seedDemoData() {
        userRepository.save(new User(DEMO_LIBRARIAN, PasswordHasher.hash(DEMO_LIBRARIAN_PASSWORD), User.ROLE_LIBRARIAN));
        if (userRepository.findByUsername(DEMO_ADMIN) == null) {
            userRepository.save(new User(DEMO_ADMIN, PasswordHasher.hash(DEMO_ADMIN_PASSWORD), User.ROLE_ADMIN));
        }

        Category software = category("Software Engineering");
        Category databases = category("Databases");
        Category networks = category("Networks");
        Category maths = category("Mathematics");

        book("Design Patterns", "Erich Gamma et al.", "9780201633610", 1994, software, 4);
        book("Patterns of Enterprise Application Architecture", "Martin Fowler", "9780321127426", 2002, software, 2);
        book("Refactoring", "Martin Fowler", "9780134757599", 2018, software, 2);
        book("Clean Code", "Robert C. Martin", "9780132350884", 2008, software, 3);
        book("Database System Concepts", "Abraham Silberschatz", "9780078022159", 2019, databases, 2);
        book("SQL Antipatterns", "Bill Karwin", "9781934356555", 2010, databases, 1);
        book("Computer Networks", "Andrew S. Tanenbaum", "9780132126953", 2010, networks, 2);
        book("Introduction to Algorithms", "Thomas H. Cormen", "9780262046305", 2022, maths, 3);

        member("Sara Ben Ali", "sara.benali@example.edu");
        member("Youssef Trabelsi", "youssef.trabelsi@example.edu");
        member("Lina Haddad", "lina.haddad@example.edu");
    }

    private Category category(String name) {
        Category category = new Category(name);
        categoryRepository.save(category);
        return category;
    }

    private void book(String title, String author, String isbn, int year, Category category, int copies) {
        Book book = new Book(title, author, isbn, year, category);
        bookRepository.save(book);
        for (int i = 1; i <= copies; i++) {
            copyRepository.save(new Copy(isbn.substring(isbn.length() - 4) + "-C" + i, book));
        }
    }

    private void member(String name, String email) {
        Member member = new Member("TMP-" + email.hashCode(), name, email, LocalDate.now());
        memberRepository.save(member);
        member.setMemberNo(String.format("M-%05d", member.getId()));
    }

    private static String setting(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            value = System.getProperty(name);
        }
        return value == null || value.isBlank() ? null : value.trim();
    }
}
