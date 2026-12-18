package com.shopflow.dto;

import com.shopflow.entity.Product;

import java.util.List;

public record ProductComboResponse(
        List<Product> products,
        double totalPrice,
        String message
) {}
