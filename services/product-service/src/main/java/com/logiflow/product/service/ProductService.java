package com.logiflow.product.service;

import com.logiflow.product.entity.Product;
import com.logiflow.product.exception.ProductAlreadyExistsException;
import com.logiflow.product.exception.ProductNotFoundException;
import com.logiflow.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional
    public Product createProduct(Product product) {
        if (product.getSku() == null || product.getSku().isBlank()) {
            throw new IllegalArgumentException("Product SKU cannot be null or empty");
        }
        if (product.getName() == null || product.getName().isBlank()) {
            throw new IllegalArgumentException("Product name cannot be null or empty");
        }
        if (product.getWeight() != null && product.getWeight() <= 0) {
            throw new IllegalArgumentException("Product weight must be positive");
        }
        if (productRepository.existsBySku(product.getSku())) {
            throw new ProductAlreadyExistsException("sku", product.getSku());
        }

        log.info("Creating product with SKU: {}", product.getSku());
        return productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public List<Product> getAllProducts() {
        log.debug("Fetching all products");
        return productRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Product getProductById(Long id) {
        log.debug("Fetching product by ID: {}", id);
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Product getProductBySku(String sku) {
        log.debug("Fetching product by SKU: {}", sku);
        return productRepository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with SKU: " + sku));
    }

    @Transactional
    public Product updateProduct(Long id, Product updated) {
        log.info("Updating product with ID: {}", id);
        Product existing = getProductById(id);
        if (updated.getName() != null && !updated.getName().isBlank()) {
            existing.setName(updated.getName());
        }
        if (updated.getDescription() != null) {
            existing.setDescription(updated.getDescription());
        }
        if (updated.getWeight() != null) {
            if (updated.getWeight() <= 0) {
                throw new IllegalArgumentException("Product weight must be positive");
            }
            existing.setWeight(updated.getWeight());
        }
        if (updated.getDimensions() != null) {
            existing.setDimensions(updated.getDimensions());
        }
        return productRepository.save(existing);
    }

    @Transactional
    public void deleteProduct(Long id) {
        log.info("Deleting product with ID: {}", id);
        if (!productRepository.existsById(id)) {
            throw new ProductNotFoundException(id);
        }
        productRepository.deleteById(id);
    }
}

