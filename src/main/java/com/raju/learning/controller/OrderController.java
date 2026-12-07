package com.raju.learning.controller;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.raju.learning.service.InventoryService;

// @formatter:off

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

  private final InventoryService inventoryService;

  @GetMapping("/stock/{productId}")
  public String getStock(
      @PathVariable String productId,
      @RequestParam(defaultValue = "false") boolean fail,
      @RequestParam(defaultValue = "0") long delayMs) {
    return inventoryService.checkStock(productId, fail, delayMs);
  }

}

//@formatter:on
