package com.raju.learning.service;

import java.util.concurrent.TimeoutException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

  private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
//  private final RestClient restClient;

  public String checkStock(String productId, boolean simulateFailure, long delayMs) {
    CircuitBreaker circuitBreaker = circuitBreakerFactory.create("inventoryService");

    return circuitBreaker.run(
        () -> callDownstreamInventory(productId, simulateFailure, delayMs),
        throwable -> fallbackStock(productId, throwable)
    );
  }

  private String callDownstreamInventory(String productId, boolean simulateFailure, long delayMs) {
    log.info("Executing downstream call for product: {} (delay={}ms, fail={})",
        productId, delayMs, simulateFailure);

    if (delayMs > 0) {
      try {
        Thread.sleep(delayMs);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException("Thread interrupted during simulated delay", e);
      }
    }

    if (simulateFailure) {
      throw new RuntimeException("Downstream inventory service returned 500 Internal Server Error");
    }

    // Example real HTTP call using Spring's RestClient:
    // return restClient.get().uri("/api/stock/{id}", productId).retrieve().body(String.class);

    return "Product [" + productId + "] is IN STOCK (42 units available)";
  }

  private String fallbackStock(String productId, Throwable throwable) {
    if (throwable instanceof CallNotPermittedException) {
      log.warn("Circuit Breaker is OPEN for product {}. Failing fast.", productId);
      return "FALLBACK (Circuit OPEN): Stock check temporarily unavailable for [" + productId + "]";
    }
    if (throwable instanceof TimeoutException) {
      log.error("Downstream call TIMED OUT (> 4s) for product {}", productId);
      return "FALLBACK (Timeout > 4s): Inventory service took too long for [" + productId + "]";
    }

    log.error("Downstream call FAILED for product {}. Reason: {}", productId, throwable.getMessage());
    return "FALLBACK (Service Error): Could not fetch live stock for [" + productId + "]";
  }

}
