package com.tienda.products.integration;


import com.tienda.products.domain.Product;
import com.tienda.products.domain.ProductStatus;
import com.tienda.products.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
    }

    @Test
    @WithMockUser
    void createProduct_flujoCompleto_debeRetornar201() throws Exception {
        String body = """
                {
                    "sku": "INT-001",
                    "name": "Producto Integración",
                    "price": 49.99
                }
                """;

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("products"))
                .andExpect(jsonPath("$.data.attributes.sku").value("INT-001"))
                .andExpect(jsonPath("$.data.attributes.status")
                        .value("ACTIVE"));
    }

    @Test
    @WithMockUser
    void createProduct_debeRetornar409_cuandoSkuDuplicado() throws Exception {
        String body = """
                {
                    "sku": "DUP-001",
                    "name": "Producto Duplicado",
                    "price": 19.99
                }
                """;

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].status").value("409"));
    }

    @Test
    @WithMockUser
    void listProducts_debeRetornarProductos() throws Exception {
        for (int i = 1; i <= 3; i++) {
            Product product = Product.builder()
                    .sku("SKU-00" + i)
                    .name("Producto " + i)
                    .price(new BigDecimal("10.00"))
                    .status(ProductStatus.ACTIVE)
                    .build();
            productRepository.save(product);
        }

        mockMvc.perform(get("/api/v1/products")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.meta.total").value(3));
    }

    @Test
    @WithMockUser
    void getProduct_debeRetornar200_cuandoExiste() throws Exception {
        Product product = Product.builder()
                .sku("GET-001")
                .name("Producto Get")
                .price(new BigDecimal("29.99"))
                .status(ProductStatus.ACTIVE)
                .build();
        Product saved = productRepository.save(product);

        mockMvc.perform(get("/api/v1/products/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.sku").value("GET-001"));
    }

    @Test
    @WithMockUser
    void getProduct_debeRetornar404_cuandoNoExiste() throws Exception {
        mockMvc.perform(get("/api/v1/products/{id}",
                        "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].status").value("404"));
    }

    @Test
    @WithMockUser
    void deleteProduct_debeRetornar204() throws Exception {
        Product product = Product.builder()
                .sku("DEL-001")
                .name("Producto a Eliminar")
                .price(new BigDecimal("9.99"))
                .status(ProductStatus.ACTIVE)
                .build();
        Product saved = productRepository.save(product);

        mockMvc.perform(delete("/api/v1/products/{id}", saved.getId())
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/products/{id}", saved.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void updateProduct_debeActualizar() throws Exception {
        Product product = Product.builder()
                .sku("UPD-001")
                .name("Nombre Original")
                .price(new BigDecimal("29.99"))
                .status(ProductStatus.ACTIVE)
                .build();
        Product saved = productRepository.save(product);

        String updateBody = """
                {
                    "name": "Nombre Actualizado",
                    "price": 39.99
                }
                """;

        mockMvc.perform(patch("/api/v1/products/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.name")
                        .value("Nombre Actualizado"));
    }
}