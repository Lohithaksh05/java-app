package com.example.productapi.config;

import com.example.productapi.model.Product;
import com.example.productapi.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seed(ProductRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new Product("Keyboard", "Mechanical keyboard", 79.99, 25));
                repository.save(new Product("Mouse", "Wireless mouse", 29.99, 40));
                repository.save(new Product("Monitor", "27-inch 4K monitor", 349.00, 10));
            }
        };
    }
}
