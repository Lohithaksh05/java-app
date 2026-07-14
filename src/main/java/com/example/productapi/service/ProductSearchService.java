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
        // Use a parameterized query to prevent SQL injection.
        // For native queries we use a positional parameter (?) and bind the
        // value with the surrounding wildcards here rather than concatenating
        // user input into the SQL string.
        String sql = "SELECT * FROM product WHERE name LIKE ?";
        Query query = entityManager.createNativeQuery(sql, Product.class);
        query.setParameter(1, "%" + (name == null ? "" : name) + "%");
        return query.getResultList();
    }
}
