package com.tienda.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tienda.inventory.controller.PurchaseController;
import com.tienda.inventory.dto.PurchaseDto;
import com.tienda.inventory.exception.InventoryExceptions;
import com.tienda.inventory.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PurchaseController.class,
        excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.security.servlet
                        .SecurityAutoConfiguration.class,
                org.springframework.boot.autoconfigure.security.servlet
                        .SecurityFilterAutoConfiguration.class
        })
class PurchaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private InventoryService inventoryService;

    @MockBean
    private com.tienda.inventory.config.JwtUtil jwtUtil;

    private PurchaseDto.Response buildPurchaseResponse(UUID productId) {
        return PurchaseDto.Response.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .quantity(5)
                .status("COMPLETED")
                .build();
    }

    // ── POST /api/v1/purchases ──────────────────────────────────────────────

    @Test
    void purchase_debeRetornar201_cuandoCompraExitosa() throws Exception {
        UUID productId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(5)
                .build();

        when(inventoryService.purchase(any(), eq(idempotencyKey)))
                .thenReturn(buildPurchaseResponse(productId));

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("purchases"))
                .andExpect(jsonPath("$.data.attributes.quantity").value(5))
                .andExpect(jsonPath("$.data.attributes.status")
                        .value("COMPLETED"));
    }

    @Test
    void purchase_debeRetornar409_cuandoStockInsuficiente() throws Exception {
        UUID productId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(999)
                .build();

        when(inventoryService.purchase(any(), eq(idempotencyKey)))
                .thenThrow(new InventoryExceptions
                        .InsufficientStockException(10, 999));

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].status").value("409"))
                .andExpect(jsonPath("$.errors[0].title").value("Conflict"))
                .andExpect(jsonPath("$.errors[0].detail").exists());
    }

    @Test
    void purchase_debeRetornar404_cuandoProductoNoExiste() throws Exception {
        UUID productId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(5)
                .build();

        when(inventoryService.purchase(any(), eq(idempotencyKey)))
                .thenThrow(new InventoryExceptions
                        .ProductNotFoundException(productId.toString()));

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"));
    }

    @Test
    void purchase_debeRetornar503_cuandoProductsServiceCaido() throws Exception {
        UUID productId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(5)
                .build();

        when(inventoryService.purchase(any(), eq(idempotencyKey)))
                .thenThrow(new InventoryExceptions
                        .ProductServiceUnavailableException(
                        "Products Service no disponible"));

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errors[0].status").value("503"));
    }

    @Test
    void purchase_debeRetornar400_cuandoDatosInvalidos() throws Exception {
        String idempotencyKey = UUID.randomUUID().toString();

        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(null)
                .quantity(0)
                .build();

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void purchase_debeRetornar201_cuandoCompraIdempotente() throws Exception {
        UUID productId = UUID.randomUUID();
        String idempotencyKey = "same-key-123";

        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(5)
                .build();

        PurchaseDto.Response existingPurchase = PurchaseDto.Response.builder()
                .id(UUID.fromString("a1b2c3d4-e5f6-7890-abcd-ef1234567890"))
                .productId(productId)
                .quantity(5)
                .status("COMPLETED")
                .build();

        when(inventoryService.purchase(any(), eq(idempotencyKey)))
                .thenReturn(existingPurchase);

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attributes.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.id")
                        .value("a1b2c3d4-e5f6-7890-abcd-ef1234567890"));
    }
}
