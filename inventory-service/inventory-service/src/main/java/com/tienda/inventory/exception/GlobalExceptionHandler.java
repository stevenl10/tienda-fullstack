package com.tienda.inventory.exception;

import com.tienda.inventory.dto.JsonApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InventoryExceptions.InventoryNotFoundException.class)
    public ResponseEntity<JsonApiResponse.ErrorResponse> handleNotFound(
            InventoryExceptions.InventoryNotFoundException ex) {
        log.warn("Inventario no encontrado: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(JsonApiResponse.error("404", "Not Found", ex.getMessage()));
    }

    @ExceptionHandler(InventoryExceptions.InsufficientStockException.class)
    public ResponseEntity<JsonApiResponse.ErrorResponse> handleInsufficientStock(
            InventoryExceptions.InsufficientStockException ex) {
        log.warn("Stock insuficiente: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(JsonApiResponse.error("409", "Conflict", ex.getMessage()));
    }

    @ExceptionHandler(InventoryExceptions.ProductNotFoundException.class)
    public ResponseEntity<JsonApiResponse.ErrorResponse> handleProductNotFound(
            InventoryExceptions.ProductNotFoundException ex) {
        log.warn("Producto no encontrado: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(JsonApiResponse.error("404", "Not Found", ex.getMessage()));
    }

    @ExceptionHandler(InventoryExceptions.ProductServiceUnavailableException.class)
    public ResponseEntity<JsonApiResponse.ErrorResponse> handleServiceUnavailable(
            InventoryExceptions.ProductServiceUnavailableException ex) {
        log.error("Products Service no disponible: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(JsonApiResponse.error("503", "Service Unavailable",
                        ex.getMessage()));
    }

    @ExceptionHandler(InventoryExceptions.InvalidPurchaseException.class)
    public ResponseEntity<JsonApiResponse.ErrorResponse> handleInvalidPurchase(
            InventoryExceptions.InvalidPurchaseException ex) {
        log.warn("Compra inválida: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(JsonApiResponse.error("422", "Unprocessable Entity",
                        ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<JsonApiResponse.ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        List<JsonApiResponse.ErrorDetail> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toErrorDetail)
                .toList();

        log.warn("Errores de validación: {}", errors.size());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(JsonApiResponse.ErrorResponse.builder()
                        .errors(errors).build());
    }

    private JsonApiResponse.ErrorDetail toErrorDetail(FieldError fieldError) {
        return JsonApiResponse.ErrorDetail.builder()
                .status("400")
                .title("Validation Error")
                .detail(fieldError.getDefaultMessage())
                .meta(Map.of("field", fieldError.getField()))
                .build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<JsonApiResponse.ErrorResponse> handleGeneric(
            Exception ex) {
        log.error("Error interno no controlado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(JsonApiResponse.error("500", "Internal Server Error",
                        "Ocurrió un error inesperado."));
    }
}