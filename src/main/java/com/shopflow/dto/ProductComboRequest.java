package com.shopflow.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProductComboRequest(
        @NotBlank
        @Size(max = 120)
        String occasion,

        @NotNull
        @Positive
        @DecimalMax("1000000.00")
        Double budget,

        @Size(max = 120)
        String style
) {}
