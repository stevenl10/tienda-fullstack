package com.tienda.inventory.mapper;

import com.tienda.inventory.domain.Inventory;
import com.tienda.inventory.domain.Purchase;
import com.tienda.inventory.dto.InventoryDto;
import com.tienda.inventory.dto.PurchaseDto;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface InventoryMapper {

    InventoryDto.Response toResponse(Inventory inventory);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "reserved",  ignore = true)
    @Mapping(target = "version",   ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Inventory toEntity(InventoryDto.CreateRequest request);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "productId", ignore = true)
    @Mapping(target = "reserved",  ignore = true)
    @Mapping(target = "version",   ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(InventoryDto.UpdateRequest request,
                      @MappingTarget Inventory inventory);

    PurchaseDto.Response toResponse(Purchase purchase);
}