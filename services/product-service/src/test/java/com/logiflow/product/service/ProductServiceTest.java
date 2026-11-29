package com.logiflow.product.service;

import com.logiflow.product.entity.Product;
import com.logiflow.product.exception.ProductAlreadyExistsException;
import com.logiflow.product.exception.ProductNotFoundException;
import com.logiflow.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .sku("SKU-BOX-100")
                .name("Corrugated Shipping Box")
                .description("Heavy duty double walled box")
                .weight(1.2)
                .dimensions("40x30x20 cm")
                .build();
    }

    @Test
    @DisplayName("createProduct: Should persist and return new product when valid")
    void createProduct_Success() {
        when(productRepository.existsBySku("SKU-BOX-100")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        Product created = productService.createProduct(sampleProduct);

        assertNotNull(created);
        assertEquals("SKU-BOX-100", created.getSku());
        assertEquals("Corrugated Shipping Box", created.getName());
        verify(productRepository, times(1)).save(sampleProduct);
    }

    @Test
    @DisplayName("createProduct: Should throw ProductAlreadyExistsException when SKU already exists")
    void createProduct_DuplicateSku_ThrowsException() {
        when(productRepository.existsBySku("SKU-BOX-100")).thenReturn(true);

        assertThrows(ProductAlreadyExistsException.class, () -> productService.createProduct(sampleProduct));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("createProduct: Should throw IllegalArgumentException when SKU is null or blank")
    void createProduct_BlankSku_ThrowsException() {
        sampleProduct.setSku("   ");

        assertThrows(IllegalArgumentException.class, () -> productService.createProduct(sampleProduct));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("getAllProducts: Should return list of all products")
    void getAllProducts_ReturnsList() {
        when(productRepository.findAll()).thenReturn(List.of(sampleProduct));

        List<Product> products = productService.getAllProducts();

        assertEquals(1, products.size());
        assertEquals("SKU-BOX-100", products.get(0).getSku());
    }

    @Test
    @DisplayName("getProductById: Should return product when ID is found")
    void getProductById_Found() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        Product product = productService.getProductById(1L);

        assertNotNull(product);
        assertEquals(1L, product.getId());
    }

    @Test
    @DisplayName("getProductById: Should throw ProductNotFoundException when ID does not exist")
    void getProductById_NotFound_ThrowsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.getProductById(99L));
    }
}

