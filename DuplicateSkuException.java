package com.stockflow.product.exception;

/**
 * Exception thrown when a product with the same SKU already exists.
 * FIX #3: Custom exception for duplicate SKU business rule violation.
 */
public class DuplicateSkuException extends RuntimeException {
    public DuplicateSkuException(String message) {
        super(message);
    }
}
