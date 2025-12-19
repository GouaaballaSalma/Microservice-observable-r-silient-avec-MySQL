package com.example.bookservice.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Client for calling the Pricing Service with Resilience4j patterns:
 * 
 * 1. @Retry - Automatically retries failed calls (3 attempts with exponential
 * backoff)
 * 2. @CircuitBreaker - Opens circuit after 50% failure rate to prevent cascade
 * failures
 * 3. Fallback - Returns default price when service is unavailable
 * 
 * WHY RESILIENCE4J?
 * - External service calls can fail (network issues, service down, timeouts)
 * - Without resilience patterns, one failing service can crash the entire
 * system
 * - Circuit breaker prevents overwhelming a struggling service with requests
 */
@Component
public class PricingClient {

    private static final Logger log = LoggerFactory.getLogger(PricingClient.class);
    private static final Double DEFAULT_PRICE = 9.99;

    private final RestTemplate restTemplate;
    private final String pricingServiceUrl;

    public PricingClient(
            @Value("${pricing.service.url}") String pricingServiceUrl) {
        this.restTemplate = new RestTemplate();
        this.pricingServiceUrl = pricingServiceUrl;
    }

    /**
     * Gets price from pricing service with retry and circuit breaker protection.
     * 
     * Flow:
     * 1. Try to call pricing service
     * 2. If fails, retry up to 3 times with exponential backoff
     * 3. If circuit is open (too many failures), go directly to fallback
     * 4. If all retries fail, call fallback method
     */
    @Retry(name = "pricing", fallbackMethod = "getDefaultPrice")
    @CircuitBreaker(name = "pricing", fallbackMethod = "getDefaultPrice")
    public Double getPrice(Long bookId) {
        log.info("Calling pricing service for book: {}", bookId);
        String url = pricingServiceUrl + "/api/pricing/" + bookId;
        Double price = restTemplate.getForObject(url, Double.class);
        log.info("Received price: {} for book: {}", price, bookId);
        return price;
    }

    /**
     * Fallback method - called when pricing service is unavailable.
     * Returns a default price so the application can continue functioning.
     * 
     * @param bookId The book ID (must match original method signature)
     * @param ex     The exception that triggered the fallback
     * @return Default price
     */
    public Double getDefaultPrice(Long bookId, Exception ex) {
        log.warn("Pricing service unavailable for book {}. Using default price. Reason: {}",
                bookId, ex.getMessage());
        return DEFAULT_PRICE;
    }
}
