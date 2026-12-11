package com.example.product.exception;

/** Thrown when no product has the requested id; mapped to 404 Not Found. */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(Long id) {
        super("No product with id " + id);
    }
}
