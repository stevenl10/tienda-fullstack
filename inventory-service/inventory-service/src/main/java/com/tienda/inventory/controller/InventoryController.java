package com.tienda.inventory.controller;

import com.tienda.inventory.dto.InventoryDto;
import com.tienda.inventory.dto.JsonApiResponse;
import com.tienda.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Inventory", description = "Gestión de inventario por producto")
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    @Operation(summary = "Consultar inventario de un producto")
    public ResponseEntity<JsonApiResponse.Single<InventoryDto.Response>> getInventory(
            @PathVariable UUID productId) {

        InventoryDto.Response response = inventoryService
                .getByProductId(productId);

        return ResponseEntity.ok(
                JsonApiResponse.single(
                        "inventory",
                        response.getId().toString(),
                        response));
    }

    @PostMapping
    @Operation(summary = "Crear inventario para un producto")
    public ResponseEntity<JsonApiResponse.Single<InventoryDto.Response>> createInventory(
            @Valid @RequestBody InventoryDto.CreateRequest request) {

        InventoryDto.Response created = inventoryService.create(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(JsonApiResponse.single(
                        "inventory",
                        created.getId().toString(),
                        created));
    }

    @PatchMapping("/{productId}")
    @Operation(summary = "Actualizar stock de un producto")
    public ResponseEntity<JsonApiResponse.Single<InventoryDto.Response>> updateInventory(
            @PathVariable UUID productId,
            @Valid @RequestBody InventoryDto.UpdateRequest request) {

        InventoryDto.Response updated = inventoryService
                .update(productId, request);

        return ResponseEntity.ok(
                JsonApiResponse.single(
                        "inventory",
                        updated.getId().toString(),
                        updated));
    }
}