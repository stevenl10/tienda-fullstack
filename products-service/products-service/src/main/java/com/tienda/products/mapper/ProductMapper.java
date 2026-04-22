package com.tienda.products.mapper;

import com.tienda.products.domain.Product;
import com.tienda.products.dto.ProductDto;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface ProductMapper {

    ProductDto.Response toResponse(Product product);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version",   ignore = true)
    @Mapping(target = "status",    constant = "ACTIVE")
    Product toEntity(ProductDto.CreateRequest request);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "sku",       ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version",   ignore = true)
    void updateEntity(ProductDto.UpdateRequest request, @MappingTarget Product product);
}