package com.tienda.products.controller;

import com.tienda.products.domain.ProductStatus;
import com.tienda.products.dto.JsonApiResponse;
import com.tienda.products.dto.ProductDto;
import com.tienda.products.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "CRUD de productos de la tienda")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Listar productos")
    public ResponseEntity<JsonApiResponse.Paginated<ProductDto.Response>> listProducts(
            @Parameter(description = "Filtrar por estado")
            @RequestParam(required = false) ProductStatus status,

            @Parameter(description = "Buscar por SKU o nombre")
            @RequestParam(required = false) String search,

            @Parameter(description = "Número de página")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Tamaño de página")
            @RequestParam(defaultValue = "10") int size,

            @Parameter(description = "Ordenar por: price o createdAt")
            @RequestParam(defaultValue = "createdAt") String sortBy,

            @Parameter(description = "Dirección: asc o desc")
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        if (!sortBy.equals("price") && !sortBy.equals("createdAt")) {
            sortBy = "createdAt";
        }

        Page<ProductDto.Response> result = productService
                .findAll(status, search, page, size, sortBy, sortDir);

        return ResponseEntity.ok(
                JsonApiResponse.paginated(
                        result.getContent(),
                        "products",
                        r -> r.getId().toString(),
                        result.getTotalElements(),
                        page,
                        size
                )
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener producto por ID")
    public ResponseEntity<JsonApiResponse.Single<ProductDto.Response>> getProduct(
            @PathVariable UUID id) {

        ProductDto.Response response = productService.findById(id);
        return ResponseEntity.ok(
                JsonApiResponse.single("products", id.toString(), response)
        );
    }

    @PostMapping
    @Operation(summary = "Crear producto")
    public ResponseEntity<JsonApiResponse.Single<ProductDto.Response>> createProduct(
            @Valid @RequestBody ProductDto.CreateRequest request) {

        ProductDto.Response created = productService.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(JsonApiResponse.single(
                        "products",
                        created.getId().toString(),
                        created));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Actualizar producto")
    public ResponseEntity<JsonApiResponse.Single<ProductDto.Response>> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody ProductDto.UpdateRequest request) {

        ProductDto.Response updated = productService.update(id, request);
        return ResponseEntity.ok(
                JsonApiResponse.single("products", id.toString(), updated)
        );
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar producto")
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/exists")
    @Operation(summary = "Verificar si producto activo existe")
    public ResponseEntity<Void> checkExists(@PathVariable UUID id) {
        boolean exists = productService.existsActiveProduct(id);
        return exists
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }
}