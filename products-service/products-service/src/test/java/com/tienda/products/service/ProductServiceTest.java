package com.tienda.products.service;

import com.tienda.products.domain.Product;
import com.tienda.products.domain.ProductStatus;
import com.tienda.products.dto.ProductDto;
import com.tienda.products.exception.ProductExceptions;
import com.tienda.products.mapper.ProductMapper;
import com.tienda.products.repository.ProductRepository;
import com.tienda.products.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductService productService;

    private Product product;
    private ProductDto.Response productResponse;
    private UUID productId;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();

        product = Product.builder()
                .id(productId)
                .sku("CAM-001")
                .name("Camisa Azul")
                .price(new BigDecimal("29.99"))
                .status(ProductStatus.ACTIVE)
                .version(0L)
                .build();

        productResponse = ProductDto.Response.builder()
                .id(productId)
                .sku("CAM-001")
                .name("Camisa Azul")
                .price(new BigDecimal("29.99"))
                .status(ProductStatus.ACTIVE)
                .build();
    }

    // ── findById ────────────────────────────────────────────────────────────

    @Test
    void findById_debeRetornarProducto_cuandoExiste() {
        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));
        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        ProductDto.Response result = productService.findById(productId);

        assertThat(result).isNotNull();
        assertThat(result.getSku()).isEqualTo("CAM-001");
        assertThat(result.getName()).isEqualTo("Camisa Azul");
        verify(productRepository).findById(productId);
    }

    @Test
    void findById_debeLanzarExcepcion_cuandoNoExiste() {
        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(productId))
                .isInstanceOf(
                        ProductExceptions.ProductNotFoundException.class)
                .hasMessageContaining(productId.toString());
    }

    // ── create ──────────────────────────────────────────────────────────────

    @Test
    void create_debeCrearProducto_cuandoSkuEsUnico() {
        ProductDto.CreateRequest request = ProductDto.CreateRequest.builder()
                .sku("CAM-001")
                .name("Camisa Azul")
                .price(new BigDecimal("29.99"))
                .build();

        when(productRepository.existsBySku("CAM-001")).thenReturn(false);
        when(productMapper.toEntity(request)).thenReturn(product);
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        ProductDto.Response result = productService.create(request);

        assertThat(result).isNotNull();
        assertThat(result.getSku()).isEqualTo("CAM-001");
        verify(productRepository).save(product);
    }

    @Test
    void create_debeLanzar409_cuandoSkuDuplicado() {
        ProductDto.CreateRequest request = ProductDto.CreateRequest.builder()
                .sku("CAM-001")
                .name("Camisa Azul")
                .price(new BigDecimal("29.99"))
                .build();

        when(productRepository.existsBySku("CAM-001")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(
                        ProductExceptions.DuplicateSkuException.class)
                .hasMessageContaining("CAM-001");

        verify(productRepository, never()).save(any());
    }

    // ── delete ──────────────────────────────────────────────────────────────

    @Test
    void delete_debeEliminarProducto_cuandoExiste() {
        when(productRepository.existsById(productId)).thenReturn(true);

        productService.delete(productId);

        verify(productRepository).deleteById(productId);
    }

    @Test
    void delete_debeLanzarExcepcion_cuandoNoExiste() {
        when(productRepository.existsById(productId)).thenReturn(false);

        assertThatThrownBy(() -> productService.delete(productId))
                .isInstanceOf(
                        ProductExceptions.ProductNotFoundException.class);

        verify(productRepository, never()).deleteById(any());
    }

    // ── existsActiveProduct ─────────────────────────────────────────────────

    @Test
    void existsActiveProduct_debeRetornarTrue_cuandoProductoActivo() {
        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        boolean result = productService.existsActiveProduct(productId);

        assertThat(result).isTrue();
    }

    @Test
    void existsActiveProduct_debeRetornarFalse_cuandoProductoInactivo() {
        product.setStatus(ProductStatus.INACTIVE);
        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        boolean result = productService.existsActiveProduct(productId);

        assertThat(result).isFalse();
    }

    @Test
    void existsActiveProduct_debeRetornarFalse_cuandoNoExiste() {
        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        boolean result = productService.existsActiveProduct(productId);

        assertThat(result).isFalse();
    }

    // ── findAll ─────────────────────────────────────────────────────────────

    @Test
    void findAll_debeRetornarPaginaDeProductos() {
        Page<Product> page = new PageImpl<>(List.of(product));
        when(productRepository.findAllWithFilters(
                eq("ACTIVE"),
                isNull(),
                eq("createdAt"),
                eq("desc"),
                any(Pageable.class)))
                .thenReturn(page);
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        var result = productService.findAll(
                ProductStatus.ACTIVE, null, 0, 10, "createdAt", "desc");

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
    }
}
