package com.shopflow.exception;

public class ProductComboSelectionException extends RuntimeException {

    public ProductComboSelectionException(String message, Throwable cause) {
        super(message, cause);
    }

    public ProductComboSelectionException(String message) {
        super(message);
    }
}
