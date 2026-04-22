package com.tienda.products.service;

import com.tienda.products.domain.Product;
import com.tienda.products.domain.ProductStatus;
import com.tienda.products.dto.ProductDto;
import com.tienda.products.exception.ProductExceptions;
import com.tienda.products.mapper.ProductMapper;
import com.tienda.products.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Transactional(readOnly = true)
    public Page<ProductDto.Response> findAll(
            ProductStatus status,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir) {

        Pageable pageable = PageRequest.of(page, size);

        String statusStr = status != null ? status.name() : null;
        String searchLower = search != null ? search.toLowerCase() : null;

        return productRepository
                .findAllWithFilters(statusStr, searchLower, sortBy, sortDir, pageable)
                .map(productMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductDto.Response findById(UUID id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .orElseThrow(() ->
                        new ProductExceptions.ProductNotFoundException(id.toString()));
    }

    @Transactional
    public ProductDto.Response create(ProductDto.CreateRequest request) {
        log.info("Creando producto con SKU={}", request.getSku());

        if (productRepository.existsBySku(request.getSku())) {
            throw new ProductExceptions.DuplicateSkuException(request.getSku());
        }

        Product product = productMapper.toEntity(request);
        Product saved  = productRepository.save(product);
        productRepository.flush();

        log.info("Producto creado id={} sku={}", saved.getId(), saved.getSku());
        return productMapper.toResponse(saved);
    }

    @Transactional
    public ProductDto.Response update(UUID id, ProductDto.UpdateRequest request) {
        log.info("Actualizando producto id={}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ProductExceptions.ProductNotFoundException(id.toString()));

        productMapper.updateEntity(request, product);
        Product saved = productRepository.save(product);
        productRepository.flush();

        log.info("Producto actualizado id={}", id);
        return productMapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        log.info("Eliminando producto id={}", id);

        if (!productRepository.existsById(id)) {
            throw new ProductExceptions.ProductNotFoundException(id.toString());
        }

        productRepository.deleteById(id);
        log.info("Producto eliminado id={}", id);
    }

    @Transactional(readOnly = true)
    public boolean existsActiveProduct(UUID id) {
        return productRepository.findById(id)
                .map(p -> p.getStatus() == ProductStatus.ACTIVE)
                .orElse(false);
    }
}