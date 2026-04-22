package com.tienda.products.exception;

public final class ProductExceptions {

    private ProductExceptions() {}

    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(String id) {
            super("Producto no encontrado con id: " + id);
        }
    }

    public static class DuplicateSkuException extends RuntimeException {
        public DuplicateSkuException(String sku) {
            super("Ya existe un producto con SKU: " + sku);
        }
    }

    public static class InvalidProductDataException extends RuntimeException {
        public InvalidProductDataException(String detail) {
            super(detail);
        }
    }
}