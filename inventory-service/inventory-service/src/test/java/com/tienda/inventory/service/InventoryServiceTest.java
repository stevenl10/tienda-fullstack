package com.tienda.inventory.service;

import com.tienda.inventory.config.ProductServiceClient;
import com.tienda.inventory.domain.Inventory;
import com.tienda.inventory.domain.Purchase;
import com.tienda.inventory.domain.PurchaseStatus;
import com.tienda.inventory.dto.InventoryDto;
import com.tienda.inventory.dto.PurchaseDto;
import com.tienda.inventory.exception.InventoryExceptions;
import com.tienda.inventory.mapper.InventoryMapper;
import com.tienda.inventory.repository.InventoryRepository;
import com.tienda.inventory.repository.PurchaseRepository;
import com.tienda.inventory.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock private InventoryRepository  inventoryRepository;
    @Mock private PurchaseRepository   purchaseRepository;
    @Mock private InventoryMapper      inventoryMapper;
    @Mock private ProductServiceClient productServiceClient;

    @InjectMocks
    private InventoryService inventoryService;

    private UUID productId;
    private Inventory inventory;
    private InventoryDto.Response inventoryResponse;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();

        inventory = Inventory.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .available(100)
                .reserved(0)
                .version(0L)
                .build();

        inventoryResponse = InventoryDto.Response.builder()
                .id(inventory.getId())
                .productId(productId)
                .available(100)
                .reserved(0)
                .build();
    }

    // ── getByProductId ──────────────────────────────────────────────────────

    @Test
    void getByProductId_debeRetornarInventario_cuandoExiste() {
        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.of(inventory));
        when(inventoryMapper.toResponse(inventory))
                .thenReturn(inventoryResponse);

        InventoryDto.Response result =
                inventoryService.getByProductId(productId);

        assertThat(result).isNotNull();
        assertThat(result.getAvailable()).isEqualTo(100);
        verify(inventoryRepository).findByProductId(productId);
    }

    @Test
    void getByProductId_debeLanzarExcepcion_cuandoNoExiste() {
        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                inventoryService.getByProductId(productId))
                .isInstanceOf(
                        InventoryExceptions.InventoryNotFoundException.class)
                .hasMessageContaining(productId.toString());
    }

    // ── create ──────────────────────────────────────────────────────────────

    @Test
    void create_debeCrearInventario_cuandoProductoExiste() {
        InventoryDto.CreateRequest request =
                InventoryDto.CreateRequest.builder()
                        .productId(productId)
                        .available(100)
                        .build();

        when(productServiceClient.productExists(productId))
                .thenReturn(true);
        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.empty());
        when(inventoryMapper.toEntity(request)).thenReturn(inventory);
        when(inventoryRepository.save(inventory)).thenReturn(inventory);
        when(inventoryMapper.toResponse(inventory))
                .thenReturn(inventoryResponse);

        InventoryDto.Response result = inventoryService.create(request);

        assertThat(result).isNotNull();
        assertThat(result.getAvailable()).isEqualTo(100);
        verify(inventoryRepository).save(inventory);
    }

    @Test
    void create_debeLanzarExcepcion_cuandoProductoNoExiste() {
        InventoryDto.CreateRequest request =
                InventoryDto.CreateRequest.builder()
                        .productId(productId)
                        .available(100)
                        .build();

        when(productServiceClient.productExists(productId))
                .thenReturn(false);

        assertThatThrownBy(() -> inventoryService.create(request))
                .isInstanceOf(
                        InventoryExceptions.ProductNotFoundException.class);

        verify(inventoryRepository, never()).save(any());
    }

    // ── purchase ────────────────────────────────────────────────────────────

    @Test
    void purchase_debeComprar_cuandoHayStockSuficiente() {
        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(5)
                .build();

        String idempotencyKey = UUID.randomUUID().toString();

        Purchase purchase = Purchase.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .quantity(5)
                .idempotencyKey(idempotencyKey)
                .status(PurchaseStatus.COMPLETED)
                .build();

        PurchaseDto.Response purchaseResponse = PurchaseDto.Response.builder()
                .id(purchase.getId())
                .productId(productId)
                .quantity(5)
                .status("COMPLETED")
                .build();

        when(purchaseRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());
        when(productServiceClient.productExists(productId))
                .thenReturn(true);
        when(inventoryRepository.findByProductIdWithLock(productId))
                .thenReturn(Optional.of(inventory));
        when(purchaseRepository.save(any())).thenReturn(purchase);
        when(inventoryMapper.toResponse(purchase))
                .thenReturn(purchaseResponse);

        PurchaseDto.Response result =
                inventoryService.purchase(request, idempotencyKey);

        assertThat(result).isNotNull();
        assertThat(result.getQuantity()).isEqualTo(5);
        assertThat(inventory.getAvailable()).isEqualTo(95);
        verify(inventoryRepository).save(inventory);
    }

    @Test
    void purchase_debeLanzar409_cuandoStockInsuficiente() {
        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(200)
                .build();

        String idempotencyKey = UUID.randomUUID().toString();

        when(purchaseRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());
        when(productServiceClient.productExists(productId))
                .thenReturn(true);
        when(inventoryRepository.findByProductIdWithLock(productId))
                .thenReturn(Optional.of(inventory));

        assertThatThrownBy(() ->
                inventoryService.purchase(request, idempotencyKey))
                .isInstanceOf(
                        InventoryExceptions.InsufficientStockException.class)
                .hasMessageContaining("100")
                .hasMessageContaining("200");

        verify(purchaseRepository, never()).save(any());
    }

    @Test
    void purchase_debeRetornarCompraExistente_cuandoKeyIdempotente() {
        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(5)
                .build();

        String idempotencyKey = "existing-key";

        Purchase existingPurchase = Purchase.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .quantity(5)
                .idempotencyKey(idempotencyKey)
                .status(PurchaseStatus.COMPLETED)
                .build();

        PurchaseDto.Response purchaseResponse = PurchaseDto.Response.builder()
                .id(existingPurchase.getId())
                .productId(productId)
                .quantity(5)
                .status("COMPLETED")
                .build();

        when(purchaseRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingPurchase));
        when(inventoryMapper.toResponse(existingPurchase))
                .thenReturn(purchaseResponse);

        PurchaseDto.Response result =
                inventoryService.purchase(request, idempotencyKey);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo("COMPLETED");

        // No debe tocar el inventario ni crear nueva compra
        verify(productServiceClient, never()).productExists(any());
        verify(inventoryRepository, never()).findByProductIdWithLock(any());
        verify(purchaseRepository, never()).save(any());
    }

    @Test
    void purchase_debeLanzarExcepcion_cuandoProductoNoExiste() {
        PurchaseDto.Request request = PurchaseDto.Request.builder()
                .productId(productId)
                .quantity(5)
                .build();

        String idempotencyKey = UUID.randomUUID().toString();

        when(purchaseRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());
        when(productServiceClient.productExists(productId))
                .thenReturn(false);

        assertThatThrownBy(() ->
                inventoryService.purchase(request, idempotencyKey))
                .isInstanceOf(
                        InventoryExceptions.ProductNotFoundException.class);

        verify(inventoryRepository, never()).findByProductIdWithLock(any());
    }
}
