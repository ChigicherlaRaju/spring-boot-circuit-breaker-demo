package com.raju.learning;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CircuitBreakerDemoApplication {

  @SuppressWarnings("resource")
  static void main(String[] args) {
    SpringApplication.run(CircuitBreakerDemoApplication.class, args);
  }

}
