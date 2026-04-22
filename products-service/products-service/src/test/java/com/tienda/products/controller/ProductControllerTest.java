package com.tienda.products.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tienda.products.controller.ProductController;
import com.tienda.products.domain.ProductStatus;
import com.tienda.products.dto.ProductDto;
import com.tienda.products.exception.ProductExceptions;
import com.tienda.products.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProductController.class,
        excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.security.servlet
                        .SecurityAutoConfiguration.class,
                org.springframework.boot.autoconfigure.security.servlet
                        .SecurityFilterAutoConfiguration.class
        })
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @MockBean
    private com.tienda.products.config.JwtUtil jwtUtil;

    private ProductDto.Response buildResponse(UUID id) {
        return ProductDto.Response.builder()
                .id(id)
                .sku("CAM-001")
                .name("Camisa Azul")
                .price(new BigDecimal("29.99"))
                .status(ProductStatus.ACTIVE)
                .build();
    }

    // ── GET /api/v1/products ────────────────────────────────────────────────

    @Test
    void listProducts_debeRetornar200_conListaVacia() throws Exception {
        Page<ProductDto.Response> emptyPage =
                new PageImpl<>(List.of());
        when(productService.findAll(any(), any(), anyInt(),
                anyInt(), anyString(), anyString()))
                .thenReturn(emptyPage);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.meta").exists());
    }

    @Test
    void listProducts_debeRetornar200_conProductos() throws Exception {
        UUID id = UUID.randomUUID();
        ProductDto.Response response = buildResponse(id);
        Page<ProductDto.Response> page = new PageImpl<>(List.of(response));

        when(productService.findAll(any(), any(), anyInt(),
                anyInt(), anyString(), anyString()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/products")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "createdAt")
                        .param("sortDir", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].type").value("products"))
                .andExpect(jsonPath("$.data[0].attributes.sku")
                        .value("CAM-001"))
                .andExpect(jsonPath("$.meta.total").value(1));
    }

    @Test
    void listProducts_debeRetornar200_conFiltroStatus() throws Exception {
        Page<ProductDto.Response> page = new PageImpl<>(List.of());
        when(productService.findAll(any(), any(), anyInt(),
                anyInt(), anyString(), anyString()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/products")
                        .param("status", "ACTIVE")
                        .param("search", "camisa"))
                .andExpect(status().isOk());
    }

    // ── GET /api/v1/products/{id} ───────────────────────────────────────────

    @Test
    void getProduct_debeRetornar200_cuandoExiste() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.findById(id)).thenReturn(buildResponse(id));

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("products"))
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.attributes.sku")
                        .value("CAM-001"));
    }

    @Test
    void getProduct_debeRetornar404_cuandoNoExiste() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.findById(id))
                .thenThrow(new ProductExceptions
                        .ProductNotFoundException(id.toString()));

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"))
                .andExpect(jsonPath("$.errors[0].title").value("Not Found"));
    }

    // ── POST /api/v1/products ───────────────────────────────────────────────

    @Test
    void createProduct_debeRetornar201_cuandoDatosValidos() throws Exception {
        UUID id = UUID.randomUUID();
        ProductDto.CreateRequest request = ProductDto.CreateRequest.builder()
                .sku("CAM-001")
                .name("Camisa Azul")
                .price(new BigDecimal("29.99"))
                .build();

        when(productService.create(any())).thenReturn(buildResponse(id));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("products"))
                .andExpect(jsonPath("$.data.attributes.sku")
                        .value("CAM-001"));
    }

    @Test
    void createProduct_debeRetornar409_cuandoSkuDuplicado() throws Exception {
        ProductDto.CreateRequest request = ProductDto.CreateRequest.builder()
                .sku("CAM-001")
                .name("Camisa Azul")
                .price(new BigDecimal("29.99"))
                .build();

        when(productService.create(any()))
                .thenThrow(new ProductExceptions
                        .DuplicateSkuException("CAM-001"));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].status").value("409"));
    }

    @Test
    void createProduct_debeRetornar400_cuandoDatosInvalidos() throws Exception {
        ProductDto.CreateRequest request = ProductDto.CreateRequest.builder()
                .sku("")
                .name("")
                .price(new BigDecimal("-1"))
                .build();

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    // ── PATCH /api/v1/products/{id} ─────────────────────────────────────────

    @Test
    void updateProduct_debeRetornar200_cuandoExiste() throws Exception {
        UUID id = UUID.randomUUID();
        ProductDto.UpdateRequest request = ProductDto.UpdateRequest.builder()
                .name("Camisa Azul Premium")
                .price(new BigDecimal("39.99"))
                .build();

        ProductDto.Response updated = ProductDto.Response.builder()
                .id(id)
                .sku("CAM-001")
                .name("Camisa Azul Premium")
                .price(new BigDecimal("39.99"))
                .status(ProductStatus.ACTIVE)
                .build();

        when(productService.update(eq(id), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.name")
                        .value("Camisa Azul Premium"))
                .andExpect(jsonPath("$.data.attributes.price")
                        .value(39.99));
    }

    @Test
    void updateProduct_debeRetornar404_cuandoNoExiste() throws Exception {
        UUID id = UUID.randomUUID();
        ProductDto.UpdateRequest request = ProductDto.UpdateRequest.builder()
                .name("Nuevo nombre")
                .build();

        when(productService.update(eq(id), any()))
                .thenThrow(new ProductExceptions
                        .ProductNotFoundException(id.toString()));

        mockMvc.perform(patch("/api/v1/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"));
    }

    // ── DELETE /api/v1/products/{id} ────────────────────────────────────────

    @Test
    void deleteProduct_debeRetornar204_cuandoExiste() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(productService).delete(id);

        mockMvc.perform(delete("/api/v1/products/{id}", id)
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteProduct_debeRetornar404_cuandoNoExiste() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new ProductExceptions.ProductNotFoundException(id.toString()))
                .when(productService).delete(id);

        mockMvc.perform(delete("/api/v1/products/{id}", id)
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"));
    }

    // ── GET /api/v1/products/{id}/exists ────────────────────────────────────

    @Test
    void checkExists_debeRetornar200_cuandoProductoActivo() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.existsActiveProduct(id)).thenReturn(true);

        mockMvc.perform(get("/api/v1/products/{id}/exists", id))
                .andExpect(status().isOk());
    }

    @Test
    void checkExists_debeRetornar404_cuandoProductoNoExiste() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.existsActiveProduct(id)).thenReturn(false);

        mockMvc.perform(get("/api/v1/products/{id}/exists", id))
                .andExpect(status().isNotFound());
    }
}