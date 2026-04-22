package com.tienda.inventory.exception;

public final class InventoryExceptions {

    private InventoryExceptions() {}

    /** 404 - No existe inventario para ese producto */
    public static class InventoryNotFoundException extends RuntimeException {
        public InventoryNotFoundException(String productId) {
            super("No existe inventario para el producto: " + productId);
        }
    }

    /** 409 - Stock insuficiente para completar la compra */
    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(int available, int requested) {
            super("Stock insuficiente. Disponible: " + available
                    + ", solicitado: " + requested);
        }
    }

    /** 404 - El producto no existe en el Products Service */
    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(String productId) {
            super("El producto no existe o está inactivo: " + productId);
        }
    }

    /** 503 - El Products Service no está disponible */
    public static class ProductServiceUnavailableException extends RuntimeException {
        public ProductServiceUnavailableException(String detail) {
            super("Products Service no disponible: " + detail);
        }
    }

    /** 422 - Datos de la compra inválidos */
    public static class InvalidPurchaseException extends RuntimeException {
        public InvalidPurchaseException(String detail) {
            super(detail);
        }
    }
}