package com.example.product.exception;

/** Thrown when a SKU is already used by another product; mapped to 409 Conflict. */
public class DuplicateSkuException extends RuntimeException {

    public DuplicateSkuException(String sku) {
        super("SKU " + sku + " is already in use");
    }
}
