package com.tienda.inventory.mapper;

import com.tienda.inventory.domain.Inventory;
import com.tienda.inventory.domain.Purchase;
import com.tienda.inventory.dto.InventoryDto;
import com.tienda.inventory.dto.PurchaseDto;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-04-21T23:10:38-0500",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 17.0.11 (Oracle Corporation)"
)
@Component
public class InventoryMapperImpl implements InventoryMapper {

    @Override
    public InventoryDto.Response toResponse(Inventory inventory) {
        if ( inventory == null ) {
            return null;
        }

        InventoryDto.Response.ResponseBuilder response = InventoryDto.Response.builder();

        response.id( inventory.getId() );
        response.productId( inventory.getProductId() );
        response.available( inventory.getAvailable() );
        response.reserved( inventory.getReserved() );
        response.createdAt( inventory.getCreatedAt() );
        response.updatedAt( inventory.getUpdatedAt() );

        return response.build();
    }

    @Override
    public Inventory toEntity(InventoryDto.CreateRequest request) {
        if ( request == null ) {
            return null;
        }

        Inventory.InventoryBuilder inventory = Inventory.builder();

        inventory.productId( request.getProductId() );
        inventory.available( request.getAvailable() );

        return inventory.build();
    }

    @Override
    public void updateEntity(InventoryDto.UpdateRequest request, Inventory inventory) {
        if ( request == null ) {
            return;
        }

        if ( request.getAvailable() != null ) {
            inventory.setAvailable( request.getAvailable() );
        }
    }

    @Override
    public PurchaseDto.Response toResponse(Purchase purchase) {
        if ( purchase == null ) {
            return null;
        }

        PurchaseDto.Response.ResponseBuilder response = PurchaseDto.Response.builder();

        response.id( purchase.getId() );
        response.productId( purchase.getProductId() );
        response.quantity( purchase.getQuantity() );
        if ( purchase.getStatus() != null ) {
            response.status( purchase.getStatus().name() );
        }
        response.createdAt( purchase.getCreatedAt() );

        return response.build();
    }
}
