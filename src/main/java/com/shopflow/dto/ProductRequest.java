package com.shopflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.logging.log4j.message.Message;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductRequest {
    @NotBlank(message = "Name is required")
    private String name;
    @NotBlank(message = "Description is required")
    private String description;
    @Positive(message = "Price must be greater than 0")
    @NotNull(message = "Price is required")
    private Double price;
    @Positive(message = "Quantity must be greater than 0")
    @NotNull(message = "Quantity is required")
    private Integer quantity;
    @NotBlank(message = "Category is required")
    private String category;
    private String image;
}
