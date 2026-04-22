package com.tienda.inventory.controller;

import com.tienda.inventory.dto.JsonApiResponse;
import com.tienda.inventory.dto.PurchaseDto;
import com.tienda.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/purchases")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Purchases", description = "Compras con control de concurrencia e idempotencia")
public class PurchaseController {

    private final InventoryService inventoryService;

    @PostMapping
    @Operation(summary = "Ejecutar una compra",
            description = "Descuenta stock con locking pesimista. " +
                    "Requiere header Idempotency-Key para evitar doble descuento.")
    public ResponseEntity<JsonApiResponse.Single<PurchaseDto.Response>> purchase(

            @Parameter(description = "Clave única para idempotencia - genera un UUID por compra")
            @RequestHeader("Idempotency-Key") String idempotencyKey,

            @Valid @RequestBody PurchaseDto.Request request) {

        PurchaseDto.Response response = inventoryService
                .purchase(request, idempotencyKey);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(JsonApiResponse.single(
                        "purchases",
                        response.getId().toString(),
                        response));
    }
}