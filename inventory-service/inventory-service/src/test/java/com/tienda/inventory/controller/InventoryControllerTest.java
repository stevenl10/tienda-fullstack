package com.tienda.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tienda.inventory.controller.InventoryController;
import com.tienda.inventory.dto.InventoryDto;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = InventoryController.class,
        excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.security.servlet
                        .SecurityAutoConfiguration.class,
                org.springframework.boot.autoconfigure.security.servlet
                        .SecurityFilterAutoConfiguration.class
        })
class InventoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private InventoryService inventoryService;

    @MockBean
    private com.tienda.inventory.config.JwtUtil jwtUtil;

    private InventoryDto.Response buildResponse(UUID productId) {
        return InventoryDto.Response.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .available(100)
                .reserved(0)
                .build();
    }

    // ── GET /api/v1/inventory/{productId} ───────────────────────────────────

    @Test
    void getInventory_debeRetornar200_cuandoExiste() throws Exception {
        UUID productId = UUID.randomUUID();
        when(inventoryService.getByProductId(productId))
                .thenReturn(buildResponse(productId));

        mockMvc.perform(get("/api/v1/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("inventory"))
                .andExpect(jsonPath("$.data.attributes.available")
                        .value(100))
                .andExpect(jsonPath("$.data.attributes.reserved")
                        .value(0));
    }

    @Test
    void getInventory_debeRetornar404_cuandoNoExiste() throws Exception {
        UUID productId = UUID.randomUUID();
        when(inventoryService.getByProductId(productId))
                .thenThrow(new InventoryExceptions
                        .InventoryNotFoundException(productId.toString()));

        mockMvc.perform(get("/api/v1/inventory/{productId}", productId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"))
                .andExpect(jsonPath("$.errors[0].title").value("Not Found"));
    }

    // ── POST /api/v1/inventory ──────────────────────────────────────────────

    @Test
    void createInventory_debeRetornar201_cuandoDatosValidos() throws Exception {
        UUID productId = UUID.randomUUID();
        InventoryDto.CreateRequest request =
                InventoryDto.CreateRequest.builder()
                        .productId(productId)
                        .available(100)
                        .build();

        when(inventoryService.create(any()))
                .thenReturn(buildResponse(productId));

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("inventory"))
                .andExpect(jsonPath("$.data.attributes.available")
                        .value(100));
    }

    @Test
    void createInventory_debeRetornar404_cuandoProductoNoExiste()
            throws Exception {
        UUID productId = UUID.randomUUID();
        InventoryDto.CreateRequest request =
                InventoryDto.CreateRequest.builder()
                        .productId(productId)
                        .available(100)
                        .build();

        when(inventoryService.create(any()))
                .thenThrow(new InventoryExceptions
                        .ProductNotFoundException(productId.toString()));

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"));
    }

    @Test
    void createInventory_debeRetornar400_cuandoDatosInvalidos()
            throws Exception {
        InventoryDto.CreateRequest request =
                InventoryDto.CreateRequest.builder()
                        .productId(null)
                        .available(-1)
                        .build();

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void createInventory_debeRetornar503_cuandoProductsServiceCaido()
            throws Exception {
        UUID productId = UUID.randomUUID();
        InventoryDto.CreateRequest request =
                InventoryDto.CreateRequest.builder()
                        .productId(productId)
                        .available(100)
                        .build();

        when(inventoryService.create(any()))
                .thenThrow(new InventoryExceptions
                        .ProductServiceUnavailableException(
                        "Products Service no disponible"));

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errors[0].status").value("503"));
    }

    // ── PATCH /api/v1/inventory/{productId} ─────────────────────────────────

    @Test
    void updateInventory_debeRetornar200_cuandoExiste() throws Exception {
        UUID productId = UUID.randomUUID();
        InventoryDto.UpdateRequest request =
                InventoryDto.UpdateRequest.builder()
                        .available(150)
                        .build();

        InventoryDto.Response updated = InventoryDto.Response.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .available(150)
                .reserved(0)
                .build();

        when(inventoryService.update(eq(productId), any()))
                .thenReturn(updated);

        mockMvc.perform(patch("/api/v1/inventory/{productId}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.available")
                        .value(150));
    }

    @Test
    void updateInventory_debeRetornar404_cuandoNoExiste() throws Exception {
        UUID productId = UUID.randomUUID();
        InventoryDto.UpdateRequest request =
                InventoryDto.UpdateRequest.builder()
                        .available(150)
                        .build();

        when(inventoryService.update(eq(productId), any()))
                .thenThrow(new InventoryExceptions
                        .InventoryNotFoundException(productId.toString()));

        mockMvc.perform(patch("/api/v1/inventory/{productId}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"));
    }
}