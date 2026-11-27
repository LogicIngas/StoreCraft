package com.example.loginpage.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ProductTest {

    @Test
    void constructorSetsProductDetailsDefaultsAndTimestamps() {
        String name = "Test product";
        String description = "A product for a unit test";
        BigDecimal price = new BigDecimal("19.99");
        LocalDateTime beforeConstruction = LocalDateTime.now();

        Product product = new Product(name, description, price, 5, "image.jpg", "Test");

        LocalDateTime afterConstruction = LocalDateTime.now();
        assertEquals(name, product.getName());
        assertEquals(description, product.getDescription());
        assertEquals(price, product.getPrice());
        assertEquals(5, product.getStockQuantity());
        assertEquals("image.jpg", product.getImageUrl());
        assertEquals("Test", product.getCategory());
        assertTrue(product.getIsActive());
        assertFalse(product.getIsSpecial());
        assertNotNull(product.getCreatedAt());
        assertNotNull(product.getUpdatedAt());
        assertFalse(product.getCreatedAt().isBefore(beforeConstruction));
        assertFalse(product.getCreatedAt().isAfter(afterConstruction));
    }
}
