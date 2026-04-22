package com.tienda.inventory.service;

import com.tienda.inventory.config.ProductServiceClient;
import com.tienda.inventory.domain.Inventory;
import com.tienda.inventory.domain.Purchase;
import com.tienda.inventory.dto.InventoryDto;
import com.tienda.inventory.dto.PurchaseDto;
import com.tienda.inventory.exception.InventoryExceptions;
import com.tienda.inventory.mapper.InventoryMapper;
import com.tienda.inventory.repository.InventoryRepository;
import com.tienda.inventory.repository.PurchaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final PurchaseRepository  purchaseRepository;
    private final InventoryMapper      inventoryMapper;
    private final ProductServiceClient productServiceClient;

    // ── Consultar inventario ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public InventoryDto.Response getByProductId(UUID productId) {
        return inventoryRepository.findByProductId(productId)
                .map(inventoryMapper::toResponse)
                .orElseThrow(() ->
                        new InventoryExceptions
                                .InventoryNotFoundException(productId.toString()));
    }

    // ── Crear inventario ────────────────────────────────────────────────────

    @Transactional
    public InventoryDto.Response create(InventoryDto.CreateRequest request) {
        log.info("Creando inventario para productId={}", request.getProductId());

        // 1. Validar que el producto existe en Products Service
        boolean exists = productServiceClient
                .productExists(request.getProductId());
        if (!exists) {
            throw new InventoryExceptions
                    .ProductNotFoundException(request.getProductId().toString());
        }

        // 2. Verificar que no existe ya un inventario para ese producto
        if (inventoryRepository.findByProductId(
                request.getProductId()).isPresent()) {
            throw new InventoryExceptions
                    .InvalidPurchaseException("Ya existe inventario " +
                    "para el producto: " + request.getProductId());
        }

        Inventory inventory = inventoryMapper.toEntity(request);
        Inventory saved     = inventoryRepository.save(inventory);
        inventoryRepository.flush();

        log.info("Inventario creado id={} productId={} available={}",
                saved.getId(), saved.getProductId(), saved.getAvailable());

        return inventoryMapper.toResponse(saved);
    }

    // ── Actualizar stock ────────────────────────────────────────────────────

    @Transactional
    public InventoryDto.Response update(UUID productId,
                                        InventoryDto.UpdateRequest request) {
        log.info("Actualizando inventario productId={}", productId);

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() ->
                        new InventoryExceptions
                                .InventoryNotFoundException(productId.toString()));

        inventoryMapper.updateEntity(request, inventory);
        Inventory saved = inventoryRepository.save(inventory);
        inventoryRepository.flush();

        log.info("Inventario actualizado productId={} available={}",
                productId, saved.getAvailable());

        return inventoryMapper.toResponse(saved);
    }

    // ── Procesar compra ─────────────────────────────────────────────────────

    @Transactional
    public PurchaseDto.Response purchase(PurchaseDto.Request request,
                                         String idempotencyKey) {

        log.info("Procesando compra productId={} quantity={} key={}",
                request.getProductId(), request.getQuantity(), idempotencyKey);

        // ── Paso 1: Idempotencia ────────────────────────────────────────────
        // Si ya existe una compra con esta key, devolvemos la original
        // sin procesar nada. El cliente obtiene el mismo resultado.
        var existing = purchaseRepository
                .findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("Compra idempotente detectada key={}", idempotencyKey);
            return inventoryMapper.toResponse(existing.get());
        }

        // ── Paso 2: Validar producto ────────────────────────────────────────
        boolean exists = productServiceClient
                .productExists(request.getProductId());
        if (!exists) {
            throw new InventoryExceptions
                    .ProductNotFoundException(
                    request.getProductId().toString());
        }

        // ── Paso 3: Locking pesimista ───────────────────────────────────────
        // SELECT FOR UPDATE — bloquea la fila hasta que termine
        // la transacción. Dos compras simultáneas van en cola.
        Inventory inventory = inventoryRepository
                .findByProductIdWithLock(request.getProductId())
                .orElseThrow(() ->
                        new InventoryExceptions.InventoryNotFoundException(
                                request.getProductId().toString()));

        // ── Paso 4: Validar stock ───────────────────────────────────────────
        if (inventory.getAvailable() < request.getQuantity()) {
            throw new InventoryExceptions.InsufficientStockException(
                    inventory.getAvailable(), request.getQuantity());
        }

        // ── Paso 5: Descontar stock ─────────────────────────────────────────
        inventory.setAvailable(
                inventory.getAvailable() - request.getQuantity());
        inventoryRepository.save(inventory);

        // ── Paso 6: Registrar la compra ─────────────────────────────────────
        Purchase purchase = Purchase.builder()
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .idempotencyKey(idempotencyKey)
                .build();
        Purchase saved = purchaseRepository.save(purchase);
        purchaseRepository.flush();

        // ── Paso 7: Publicar evento ─────────────────────────────────────────
        log.info("InventoryChanged productId={} available={} quantity={} " +
                        "purchaseId={} correlationId={}",
                request.getProductId(),
                inventory.getAvailable(),
                request.getQuantity(),
                saved.getId(),
                idempotencyKey);

        log.info("Compra completada purchaseId={}", saved.getId());
        return inventoryMapper.toResponse(saved);
    }
}