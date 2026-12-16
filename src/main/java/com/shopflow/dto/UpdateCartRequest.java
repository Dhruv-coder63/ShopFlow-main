package com.shopflow.dto;

import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class UpdateCartRequest {
    @Positive
    private Integer quantity;
}
