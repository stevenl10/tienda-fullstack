package com.tienda.inventory.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

public final class InventoryDto {

    private InventoryDto() {}

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRequest {

        @NotNull(message = "El productId es obligatorio")
        private UUID productId;

        @NotNull(message = "El stock disponible es obligatorio")
        @Min(value = 0, message = "El stock no puede ser negativo")
        private Integer available;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateRequest {

        @Min(value = 0, message = "El stock no puede ser negativo")
        private Integer available;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private UUID id;
        private UUID productId;
        private Integer available;
        private Integer reserved;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
    }
}