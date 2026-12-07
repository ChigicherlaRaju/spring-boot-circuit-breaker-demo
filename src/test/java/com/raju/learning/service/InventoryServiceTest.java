package com.raju.learning.service;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class InventoryServiceTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void shouldReturnStockWhenServiceIsHealthy() throws Exception {
    mockMvc.perform(get("/api/orders/stock/SKU-100"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Product [SKU-100] is IN STOCK")));
  }

  @Test
  void shouldTriggerFallbackWhenTimeoutExceedsFourSeconds() throws Exception {
    mockMvc.perform(get("/api/orders/stock/SKU-100")
            .param("delayMs", "4500"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("FALLBACK (Timeout > 4s)")));
  }

  @Test
  void shouldOpenCircuitAfterFailuresAndRecoverAfterWaitDuration() throws Exception {
    // 1. Trigger 5 failures to trip the circuit (minimumNumberOfCalls=5, failureRateThreshold=50%)
    for (int i = 0; i < 5; i++) {
      mockMvc.perform(get("/api/orders/stock/SKU-200")
              .param("fail", "true"))
          .andExpect(status().isOk())
          .andExpect(content().string(containsString("FALLBACK (Service Error)")));
    }

    // 2. Next call should fail fast with Circuit OPEN even when fail=false
    mockMvc.perform(get("/api/orders/stock/SKU-200")
            .param("fail", "false"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("FALLBACK (Circuit OPEN)")));

    // 3. Wait 10.5 seconds for waitDurationInOpenState (10s) to elapse -> transitions to HALF_OPEN
    Thread.sleep(Duration.ofSeconds(10).plusMillis(500).toMillis());

    // 4. Send 3 successful calls (permittedNumberOfCallsInHalfOpenState=3) to close the circuit
    for (int i = 0; i < 3; i++) {
      mockMvc.perform(get("/api/orders/stock/SKU-200")
              .param("fail", "false"))
          .andExpect(status().isOk())
          .andExpect(content().string(containsString("Product [SKU-200] is IN STOCK")));
    }
  }

}