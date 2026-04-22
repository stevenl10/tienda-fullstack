package com.tienda.inventory.config;

import com.tienda.inventory.exception.InventoryExceptions;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.UUID;

@Slf4j
@Component
public class ProductServiceClient {

    private final WebClient webClient;
    private final String apiKey;

    public ProductServiceClient(
            @Value("${products-service.url}") String baseUrl,
            @Value("${products-service.api-key}") String apiKey) {

        this.apiKey = apiKey;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Api-Key", apiKey)
                .build();
    }

    /**
     * Verifica si un producto existe y está activo.
     * Tiene circuit breaker + retry configurados en application.yml.
     * Si falla, el fallback lanza una excepción clara.
     */
    @CircuitBreaker(name = "products-service", fallbackMethod = "existsFallback")
    @Retry(name = "products-service")
    public boolean productExists(UUID productId) {
        log.debug("Verificando existencia del producto id={}", productId);

        try {
            webClient.get()
                    .uri("/api/v1/products/{id}/exists", productId)
                    .retrieve()
                    .toBodilessEntity()
                    .block(Duration.ofSeconds(5));

            log.debug("Producto existe id={}", productId);
            return true;

        } catch (WebClientResponseException.NotFound ex) {
            log.warn("Producto no encontrado id={}", productId);
            return false;

        } catch (WebClientResponseException ex) {
            log.error("Error al verificar producto id={} status={}",
                    productId, ex.getStatusCode());
            throw new InventoryExceptions
                    .ProductServiceUnavailableException(
                    "Error HTTP: " + ex.getStatusCode());
        }
    }

    /**
     * Fallback que se ejecuta cuando el circuit breaker está abierto
     * o cuando se agotan los reintentos.
     * El nombre del método y la firma deben coincidir exactamente.
     */
    public boolean existsFallback(UUID productId, Exception ex) {
        log.error("Circuit breaker activo para products-service. " +
                "productId={} error={}", productId, ex.getMessage());
        throw new InventoryExceptions
                .ProductServiceUnavailableException(
                "Products Service no disponible en este momento");
    }
}