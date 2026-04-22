package com.tienda.inventory.exception;

import com.tienda.inventory.exception.GlobalExceptionHandler;
import com.tienda.inventory.exception.InventoryExceptions;
import com.tienda.inventory.dto.JsonApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    // ── 404 ────────────────────────────────────────────────────────────────

    @Test
    void handleNotFound_debeRetornar404() {
        var ex = new InventoryExceptions
                .InventoryNotFoundException("uuid-123");

        ResponseEntity<JsonApiResponse.ErrorResponse> response =
                handler.handleNotFound(ex);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getErrors().get(0).getStatus())
                .isEqualTo("404");
        assertThat(response.getBody().getErrors().get(0).getTitle())
                .isEqualTo("Not Found");
        assertThat(response.getBody().getErrors().get(0).getDetail())
                .contains("uuid-123");
    }

    @Test
    void handleProductNotFound_debeRetornar404() {
        var ex = new InventoryExceptions
                .ProductNotFoundException("uuid-456");

        ResponseEntity<JsonApiResponse.ErrorResponse> response =
                handler.handleProductNotFound(ex);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getErrors().get(0).getStatus())
                .isEqualTo("404");
        assertThat(response.getBody().getErrors().get(0).getDetail())
                .contains("uuid-456");
    }

    // ── 409 ────────────────────────────────────────────────────────────────

    @Test
    void handleInsufficientStock_debeRetornar409() {
        var ex = new InventoryExceptions
                .InsufficientStockException(10, 50);

        ResponseEntity<JsonApiResponse.ErrorResponse> response =
                handler.handleInsufficientStock(ex);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getErrors().get(0).getStatus())
                .isEqualTo("409");
        assertThat(response.getBody().getErrors().get(0).getTitle())
                .isEqualTo("Conflict");
        assertThat(response.getBody().getErrors().get(0).getDetail())
                .contains("10")
                .contains("50");
    }

    // ── 422 ────────────────────────────────────────────────────────────────

    @Test
    void handleInvalidPurchase_debeRetornar422() {
        var ex = new InventoryExceptions
                .InvalidPurchaseException("Compra inválida");

        ResponseEntity<JsonApiResponse.ErrorResponse> response =
                handler.handleInvalidPurchase(ex);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody().getErrors().get(0).getStatus())
                .isEqualTo("422");
        assertThat(response.getBody().getErrors().get(0).getDetail())
                .isEqualTo("Compra inválida");
    }

    // ── 503 ────────────────────────────────────────────────────────────────

    @Test
    void handleServiceUnavailable_debeRetornar503() {
        var ex = new InventoryExceptions
                .ProductServiceUnavailableException("Service down");

        ResponseEntity<JsonApiResponse.ErrorResponse> response =
                handler.handleServiceUnavailable(ex);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().getErrors().get(0).getStatus())
                .isEqualTo("503");
        assertThat(response.getBody().getErrors().get(0).getTitle())
                .isEqualTo("Service Unavailable");
    }

    // ── 400 Bean Validation ─────────────────────────────────────────────────

    @Test
    void handleValidationErrors_debeRetornar400() {
        MethodArgumentNotValidException ex =
                mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);

        FieldError fieldError = new FieldError(
                "request", "quantity",
                "La cantidad debe ser mayor a 0");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors())
                .thenReturn(List.of(fieldError));

        ResponseEntity<JsonApiResponse.ErrorResponse> response =
                handler.handleValidationErrors(ex);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getStatus())
                .isEqualTo("400");
        assertThat(response.getBody().getErrors().get(0).getDetail())
                .isEqualTo("La cantidad debe ser mayor a 0");
    }

    // ── 500 ────────────────────────────────────────────────────────────────

    @Test
    void handleGeneric_debeRetornar500() {
        var ex = new RuntimeException("Error inesperado");

        ResponseEntity<JsonApiResponse.ErrorResponse> response =
                handler.handleGeneric(ex);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getErrors().get(0).getStatus())
                .isEqualTo("500");
        assertThat(response.getBody().getErrors().get(0).getTitle())
                .isEqualTo("Internal Server Error");
    }
}