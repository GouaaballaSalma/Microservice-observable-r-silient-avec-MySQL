package com.example.bookservice.service;

import com.example.bookservice.client.PricingClient;
import com.example.bookservice.model.Book;
import com.example.bookservice.model.DistributedLock;
import com.example.bookservice.repository.BookRepository;
import com.example.bookservice.repository.LockRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Book Service - Business logic with distributed locking
 * 
 * WHY DISTRIBUTED LOCK?
 * In a multi-instance deployment (book-service-1, book-service-2,
 * book-service-3),
 * Java's synchronized keyword DOES NOT WORK because each instance runs in
 * its own JVM. The synchronized lock is JVM-local.
 * 
 * SOLUTION:
 * Use database-level locking with SELECT FOR UPDATE. Since all instances
 * share the same database, the lock works across all instances.
 * 
 * EXAMPLE SCENARIO:
 * - User tries to create a book with a unique constraint
 * - Without distributed lock: Both instances might pass validation
 * and try to insert, causing a duplicate
 * - With distributed lock: Only one instance can process at a time
 */
@Service
public class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);
    private static final String BOOK_CREATION_LOCK = "BOOK_CREATION_LOCK";

    private final BookRepository bookRepository;
    private final LockRepository lockRepository;
    private final PricingClient pricingClient;
    private final String instanceId;

    public BookService(BookRepository bookRepository,
            LockRepository lockRepository,
            PricingClient pricingClient) {
        this.bookRepository = bookRepository;
        this.lockRepository = lockRepository;
        this.pricingClient = pricingClient;
        this.instanceId = UUID.randomUUID().toString().substring(0, 8);
        log.info("BookService initialized with instance ID: {}", instanceId);
    }

    /**
     * Initialize the distributed lock entry in database
     */
    @PostConstruct
    @Transactional
    public void initLock() {
        if (!lockRepository.existsById(BOOK_CREATION_LOCK)) {
            lockRepository.save(new DistributedLock(BOOK_CREATION_LOCK, "SYSTEM"));
            log.info("Initialized distributed lock: {}", BOOK_CREATION_LOCK);
        }
    }

    /**
     * Get all books
     */
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    /**
     * Get a book by ID, enriched with price from pricing service
     */
    public Optional<Book> getBookById(Long id) {
        return bookRepository.findById(id)
                .map(book -> {
                    // Get price from pricing service (with retry & circuit breaker)
                    Double price = pricingClient.getPrice(id);
                    book.setPrice(price);
                    return book;
                });
    }

    /**
     * Create a book with distributed locking
     * 
     * This method demonstrates why synchronized doesn't work in multi-instance:
     * - synchronized only locks within ONE JVM
     * - Database lock (SELECT FOR UPDATE) locks across ALL instances
     * 
     * @param book The book to create
     * @return The created book with generated ID
     */
    @Transactional
    public Book createBook(Book book) {
        log.info("[Instance {}] Attempting to acquire distributed lock...", instanceId);

        // Acquire distributed lock - this blocks other instances
        lockRepository.findByLockNameWithLock(BOOK_CREATION_LOCK)
                .ifPresent(lock -> {
                    lock.setLockedBy(instanceId);
                    lock.setLockedAt(System.currentTimeMillis());
                    lockRepository.save(lock);
                });

        log.info("[Instance {}] Lock acquired! Creating book: {}", instanceId, book.getTitle());

        // Simulate some processing time to demonstrate locking
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Book savedBook = bookRepository.save(book);
        log.info("[Instance {}] Book created with ID: {}", instanceId, savedBook.getId());

        // Lock is automatically released when transaction commits
        return savedBook;
    }

    /**
     * Update a book
     */
    @Transactional
    public Optional<Book> updateBook(Long id, Book bookDetails) {
        return bookRepository.findById(id)
                .map(book -> {
                    book.setTitle(bookDetails.getTitle());
                    book.setAuthor(bookDetails.getAuthor());
                    return bookRepository.save(book);
                });
    }

    /**
     * Delete a book
     */
    @Transactional
    public boolean deleteBook(Long id) {
        return bookRepository.findById(id)
                .map(book -> {
                    bookRepository.delete(book);
                    return true;
                })
                .orElse(false);
    }
}
