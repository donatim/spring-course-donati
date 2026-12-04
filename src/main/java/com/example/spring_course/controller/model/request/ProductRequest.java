package com.example.spring_course.controller.model.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

public record ProductRequest(
        @NotBlank
        String name,
        String description,
        @NotNull
        @DecimalMin("0.01")
        BigDecimal price,
        @NotBlank
        String category,
        String brand,
        Map<String, Object> technicalDetails
) {
    public ProductRequest(
            String name,
            String description,
            BigDecimal price,
            String category,
            String brand
    ) {
        this(name, description, price, category, brand, null);
    }
}
