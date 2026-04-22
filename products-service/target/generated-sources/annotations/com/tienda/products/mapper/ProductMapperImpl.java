package com.tienda.products.mapper;

import com.tienda.products.domain.Product;
import com.tienda.products.domain.ProductStatus;
import com.tienda.products.dto.ProductDto;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-04-21T23:30:49-0500",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 17.0.11 (Oracle Corporation)"
)
@Component
public class ProductMapperImpl implements ProductMapper {

    @Override
    public ProductDto.Response toResponse(Product product) {
        if ( product == null ) {
            return null;
        }

        ProductDto.Response.ResponseBuilder response = ProductDto.Response.builder();

        response.id( product.getId() );
        response.sku( product.getSku() );
        response.name( product.getName() );
        response.price( product.getPrice() );
        response.status( product.getStatus() );
        response.createdAt( product.getCreatedAt() );
        response.updatedAt( product.getUpdatedAt() );

        return response.build();
    }

    @Override
    public Product toEntity(ProductDto.CreateRequest request) {
        if ( request == null ) {
            return null;
        }

        Product.ProductBuilder product = Product.builder();

        product.sku( request.getSku() );
        product.name( request.getName() );
        product.price( request.getPrice() );

        product.status( ProductStatus.ACTIVE );

        return product.build();
    }

    @Override
    public void updateEntity(ProductDto.UpdateRequest request, Product product) {
        if ( request == null ) {
            return;
        }

        if ( request.getName() != null ) {
            product.setName( request.getName() );
        }
        if ( request.getPrice() != null ) {
            product.setPrice( request.getPrice() );
        }
        if ( request.getStatus() != null ) {
            product.setStatus( request.getStatus() );
        }
    }
}
