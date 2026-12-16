package com.shopflow.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CartItem {
    private String productId;
    private String productName;
    private Double price;
    private Integer quantity;

    public Double getSubtotal() {
        return price * quantity;
    }
}
