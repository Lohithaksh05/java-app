package com.example.productapi.service;

import com.example.productapi.model.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductSearchService {

    private final EntityManager entityManager;

    public ProductSearchService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    // NOTE: intentionally vulnerable to SQL injection (test target for the fix agent).
    // The user-supplied `name` is concatenated directly into a native SQL query.
    @SuppressWarnings("unchecked")
    public List<Product> searchByName(String name) {
        String sql = "SELECT * FROM product WHERE name LIKE '%" + name + "%'";
        Query query = entityManager.createNativeQuery(sql, Product.class);
        return query.getResultList();
    }
}
