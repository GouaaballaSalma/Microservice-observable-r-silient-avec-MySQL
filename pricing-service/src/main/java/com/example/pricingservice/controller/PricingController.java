package com.example.pricingservice.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Pricing Controller - Returns prices for books
 * This is the service called by book-service with Resilience4j protection
 */
@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private static final Logger log = LoggerFactory.getLogger(PricingController.class);
    private final Map<Long, Double> prices = new HashMap<>();
    private final Random random = new Random();

    public PricingController() {
        // Initialize some default prices
        prices.put(1L, 19.99);
        prices.put(2L, 24.99);
        prices.put(3L, 14.99);
    }

    /**
     * GET /api/pricing/{bookId} - Get price for a book
     * 
     * The book-service calls this endpoint with:
     * - @Retry: retries 3 times if this fails
     * - @CircuitBreaker: stops calling if too many failures
     * - Fallback: returns default price if unavailable
     */
    @GetMapping("/{bookId}")
    public Double getPrice(@PathVariable Long bookId) {
        log.info("Pricing request received for book: {}", bookId);

        // Return known price or generate a random one
        Double price = prices.computeIfAbsent(bookId,
                id -> 10.0 + random.nextDouble() * 40.0);

        log.info("Returning price {} for book {}", price, bookId);
        return Math.round(price * 100.0) / 100.0; // Round to 2 decimals
    }

    /**
     * POST /api/pricing - Create/update a price
     */
    @PostMapping
    public Map<String, Object> setPrice(@RequestBody Map<String, Object> request) {
        Long bookId = Long.valueOf(request.get("bookId").toString());
        Double price = Double.valueOf(request.get("price").toString());
        prices.put(bookId, price);

        return Map.of(
                "bookId", bookId,
                "price", price,
                "status", "created");
    }
}
