package com.tienda.products.repository;

import com.tienda.products.domain.Product;
import com.tienda.products.domain.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, UUID id);

    Optional<Product> findBySku(String sku);

    @Query(value = """
    SELECT * FROM products
    WHERE (CAST(:status AS VARCHAR) IS NULL OR status = CAST(:status AS VARCHAR))
      AND (CAST(:search AS VARCHAR) IS NULL
           OR LOWER(sku)  LIKE LOWER(CONCAT('%', CAST(:search AS VARCHAR), '%'))
           OR LOWER(name) LIKE LOWER(CONCAT('%', CAST(:search AS VARCHAR), '%')))
    ORDER BY
      CASE WHEN :sortBy = 'price' AND :sortDir = 'asc'  THEN price::text END ASC,
      CASE WHEN :sortBy = 'price' AND :sortDir = 'desc' THEN price::text END DESC,
      CASE WHEN :sortBy = 'createdAt' AND :sortDir = 'asc'  THEN created_at::text END ASC,
      CASE WHEN :sortBy = 'createdAt' AND :sortDir = 'desc' THEN created_at::text END DESC
    """,
            countQuery = """
    SELECT COUNT(*) FROM products
    WHERE (CAST(:status AS VARCHAR) IS NULL OR status = CAST(:status AS VARCHAR))
      AND (CAST(:search AS VARCHAR) IS NULL
           OR LOWER(sku)  LIKE LOWER(CONCAT('%', CAST(:search AS VARCHAR), '%'))
           OR LOWER(name) LIKE LOWER(CONCAT('%', CAST(:search AS VARCHAR), '%')))
    """,
            nativeQuery = true)
    Page<Product> findAllWithFilters(
            @Param("status") String status,
            @Param("search") String search,
            @Param("sortBy") String sortBy,
            @Param("sortDir") String sortDir,
            Pageable pageable
    );
}