package com.raju.learning.config;

import java.time.Duration;

import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;

// @formatter:off

@Configuration
public class CircuitBreakerConfiguration {

  @Bean
  RestClient restClient() {
    // Pointing to a simulated or external inventory service
    return RestClient.builder().baseUrl("http://localhost:9090").build();
  }

  @Bean
  Customizer<Resilience4JCircuitBreakerFactory> defaultCustomizer() {
    return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
        .timeLimiterConfig(TimeLimiterConfig.custom()
            .timeoutDuration(Duration.ofSeconds(4))
            .build())
        .circuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
        .build());
  }

  // Optional: Override thresholds specifically for "inventoryService" so you can easily test it
  // (CircuitBreakerConfig.ofDefaults() requires 100 calls before calculating failure rate)
  @Bean
  Customizer<Resilience4JCircuitBreakerFactory> inventoryServiceCustomizer() {
    CircuitBreakerConfig customCbConfig = CircuitBreakerConfig.custom()
        .slidingWindowSize(10)
        .minimumNumberOfCalls(5)
        .failureRateThreshold(50.0f)
        .waitDurationInOpenState(Duration.ofSeconds(10))
        .permittedNumberOfCallsInHalfOpenState(3)
        .automaticTransitionFromOpenToHalfOpenEnabled(true)
        .build();

    return factory -> factory.configure(builder -> builder
            .timeLimiterConfig(TimeLimiterConfig.custom()
                .timeoutDuration(Duration.ofSeconds(4))
                .build())
            .circuitBreakerConfig(customCbConfig),
        "inventoryService");
  }

}

//@formatter:on
