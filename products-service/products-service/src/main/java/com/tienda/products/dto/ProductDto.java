package com.tienda.products.dto;

import com.tienda.products.domain.ProductStatus;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class ProductDto {

    private ProductDto() {}

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRequest {

        @NotBlank(message = "El SKU es obligatorio")
        @Size(max = 100, message = "El SKU no puede superar 100 caracteres")
        @Pattern(regexp = "^[A-Z0-9\\-_]+$",
                message = "El SKU solo admite letras mayúsculas, números, guiones y guiones bajos")
        private String sku;

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 255, message = "El nombre no puede superar 255 caracteres")
        private String name;

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.0", inclusive = true,
                message = "El precio debe ser mayor o igual a 0")
        @Digits(integer = 15, fraction = 4,
                message = "El precio no es válido")
        private BigDecimal price;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateRequest {

        @Size(max = 255, message = "El nombre no puede superar 255 caracteres")
        private String name;

        @DecimalMin(value = "0.0", inclusive = true,
                message = "El precio debe ser mayor o igual a 0")
        @Digits(integer = 15, fraction = 4,
                message = "El precio no es válido")
        private BigDecimal price;

        private ProductStatus status;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private UUID id;
        private String sku;
        private String name;
        private BigDecimal price;
        private ProductStatus status;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
    }
}