package com.tienda.inventory.integration;

import com.tienda.inventory.config.ProductServiceClient;
import com.tienda.inventory.domain.Inventory;
import com.tienda.inventory.repository.InventoryRepository;
import com.tienda.inventory.repository.PurchaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @MockBean
    private ProductServiceClient productServiceClient;

    @BeforeEach
    void setUp() {
        purchaseRepository.deleteAll();
        inventoryRepository.deleteAll();
        when(productServiceClient.productExists(any()))
                .thenReturn(true);
    }

    // ── POST /api/v1/inventory ──────────────────────────────────────────────

    @Test
    @WithMockUser
    void createInventory_flujoCompleto_debeRetornar201() throws Exception {
        UUID productId = UUID.randomUUID();
        String body = String.format("""
                {
                    "productId": "%s",
                    "available": 100
                }
                """, productId);

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("inventory"))
                .andExpect(jsonPath("$.data.attributes.available").value(100))
                .andExpect(jsonPath("$.data.attributes.reserved").value(0));
    }

    @Test
    @WithMockUser
    void createInventory_debeRetornar422_cuandoYaExiste() throws Exception {
        UUID productId = UUID.randomUUID();
        String body = String.format("""
                {
                    "productId": "%s",
                    "available": 100
                }
                """, productId);

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].status").value("422"));
    }

    // ── GET /api/v1/inventory/{productId} ──────────────────────────────────

    @Test
    @WithMockUser
    void getInventory_debeRetornar200_cuandoExiste() throws Exception {
        UUID productId = UUID.randomUUID();
        Inventory inventory = Inventory.builder()
                .productId(productId)
                .available(50)
                .reserved(0)
                .build();
        inventoryRepository.save(inventory);

        mockMvc.perform(get("/api/v1/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.available").value(50))
                .andExpect(jsonPath("$.data.attributes.reserved").value(0));
    }

    @Test
    @WithMockUser
    void getInventory_debeRetornar404_cuandoNoExiste() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/{productId}",
                        UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"));
    }

    // ── PATCH /api/v1/inventory/{productId} ────────────────────────────────

    @Test
    @WithMockUser
    void updateInventory_debeActualizarStock() throws Exception {
        UUID productId = UUID.randomUUID();
        Inventory inventory = Inventory.builder()
                .productId(productId)
                .available(50)
                .reserved(0)
                .build();
        inventoryRepository.save(inventory);

        String body = """
                {
                    "available": 150
                }
                """;

        mockMvc.perform(patch("/api/v1/inventory/{productId}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.available").value(150));
    }

    // ── POST /api/v1/purchases ──────────────────────────────────────────────

    @Test
    @WithMockUser
    void purchase_flujoCompleto_debeDescontarStock() throws Exception {
        UUID productId = UUID.randomUUID();
        Inventory inventory = Inventory.builder()
                .productId(productId)
                .available(100)
                .reserved(0)
                .build();
        inventoryRepository.save(inventory);

        String body = String.format("""
                {
                    "productId": "%s",
                    "quantity": 5
                }
                """, productId);

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attributes.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.attributes.quantity").value(5));

        mockMvc.perform(get("/api/v1/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.available").value(95));
    }

    @Test
    @WithMockUser
    void purchase_debeRetornar409_cuandoStockInsuficiente() throws Exception {
        UUID productId = UUID.randomUUID();
        Inventory inventory = Inventory.builder()
                .productId(productId)
                .available(10)
                .reserved(0)
                .build();
        inventoryRepository.save(inventory);

        String body = String.format("""
                {
                    "productId": "%s",
                    "quantity": 999
                }
                """, productId);

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].status").value("409"))
                .andExpect(jsonPath("$.errors[0].detail").exists());
    }

    @Test
    @WithMockUser
    void purchase_debeSerIdempotente() throws Exception {
        UUID productId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        Inventory inventory = Inventory.builder()
                .productId(productId)
                .available(100)
                .reserved(0)
                .build();
        inventoryRepository.save(inventory);

        String body = String.format("""
                {
                    "productId": "%s",
                    "quantity": 5
                }
                """, productId);

        // Primera compra
        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isCreated());

        // Segunda compra con misma key — stock no debe bajar de nuevo
        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isCreated());

        // Verificar que el stock solo bajó 5, no 10
        mockMvc.perform(get("/api/v1/inventory/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.available").value(95));
    }
}
