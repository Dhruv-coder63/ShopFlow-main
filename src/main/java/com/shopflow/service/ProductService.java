
package com.shopflow.service;

import com.shopflow.dto.ProductRequest;
import com.shopflow.dto.ProductResponse;
import com.shopflow.entity.Product;
import com.shopflow.exception.ProductNotFoundException;
import com.shopflow.repository.ProductRepository;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @CacheEvict(cacheNames = "products", allEntries = true)
    public ProductResponse createProduct(ProductRequest request) {

        Product product = new Product();

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setQuantity(request.getQuantity());
        product.setCategory(request.getCategory());
        product.setBrand(request.getBrand());
        product.setImage(request.getImage());

        Product savedProduct = productRepository.save(product);

        return convertToResponse(savedProduct);
    }

    @Cacheable("products")
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::convertToResponse).toList();
    }

    public ProductResponse getProductById(String id) {
        Product product = productRepository.findById(parseId(id))
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product not found with id: " + id));

        return convertToResponse(product);
    }

    @CacheEvict(cacheNames = "products", allEntries = true)
    public void deleteProduct(String id) {
        Product product = productRepository.findById(parseId(id))
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product not found with id: " + id));

        productRepository.delete(product);
    }

    @CacheEvict(cacheNames = "products", allEntries = true)
    public ProductResponse updateProduct(String id, ProductRequest request) {

        Product existingProduct = productRepository.findById(parseId(id))
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product not found with id: " + id));

        existingProduct.setName(request.getName());
        existingProduct.setDescription(request.getDescription());
        existingProduct.setPrice(request.getPrice());
        existingProduct.setQuantity(request.getQuantity());
        existingProduct.setCategory(request.getCategory());
        existingProduct.setBrand(request.getBrand());
        existingProduct.setImage(request.getImage());

        Product updatedProduct = productRepository.save(existingProduct);

        return convertToResponse(updatedProduct);
    }

    public List<Product> getProductsByCategory(String category) {
        return productRepository.findByCategory(category);
    }

    public List<Product> getProductsByBrand(String brand) {
        return productRepository.findByBrandIgnoreCase(brand);
    }

    public List<Product> searchProducts(String name) {
        return productRepository.findByNameContainingIgnoreCase(name);
    }

    public Page<Product> getProducts(Pageable pageable) {
        return productRepository.findAll(pageable);
    }

    private ProductResponse convertToResponse(Product product) {

        ProductResponse response = new ProductResponse();

        response.setId(product.getId().toHexString());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setPrice(product.getPrice());
        response.setQuantity(product.getQuantity());
        response.setCategory(product.getCategory());
        response.setBrand(product.getBrand());
        response.setImage(product.getImage());

        return response;
    }

    private ObjectId parseId(String id) {
        if (!ObjectId.isValid(id)) {
            throw new ProductNotFoundException("Product not found with id: " + id);
        }
        return new ObjectId(id);
    }

}
