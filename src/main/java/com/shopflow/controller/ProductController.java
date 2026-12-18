package com.shopflow.controller;

import com.shopflow.dto.ApiResponse;
import com.shopflow.dto.ProductComboRequest;
import com.shopflow.dto.ProductComboResponse;
import com.shopflow.dto.ProductRequest;
import com.shopflow.dto.ProductResponse;
import com.shopflow.entity.Product;
import com.shopflow.service.ProductComboService;
import com.shopflow.service.ProductService;
import com.shopflow.service.ProductRecommendationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService productService;
    private final ProductRecommendationService recommendationService;
    private final ProductComboService comboService;

    public ProductController(
            ProductService productService,
            ProductRecommendationService recommendationService,
            ProductComboService comboService
    ) {
        this.productService = productService;
        this.recommendationService = recommendationService;
        this.comboService = comboService;
    }
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request){
        ProductResponse productResponse = productService.createProduct(request);
        ApiResponse<ProductResponse> response = new ApiResponse<>(true,"Product created successfully",productResponse);
        return ResponseEntity.status(HttpStatus.CREATED).body(response.getData());
    }
    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts(){
        return ResponseEntity.ok(
                productService.getAllProducts()
        );
    }
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable String id){
        return ResponseEntity.ok(
                productService.getProductById(id)
        );
    }
    @GetMapping("/{id}/recommendations")
    public ResponseEntity<List<Product>> getRecommendations(@PathVariable String id) {
        return ResponseEntity.ok(recommendationService.recommend(id));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable String id){
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable String id,@Valid @RequestBody ProductRequest request){
        ProductResponse productResponse=productService.updateProduct(id,request);
        ApiResponse<ProductResponse> response = new ApiResponse<>(true,"Product updated successfully",productResponse);
        return ResponseEntity.ok(response.getData());

    }
    @GetMapping("/category/{category}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category){
        return ResponseEntity.ok(
                productService.getProductsByCategory(category)
        );
    }
    @GetMapping("/brand/{brand}")
    public ResponseEntity<List<Product>> getProductsByBrand(@PathVariable String brand) {
        return ResponseEntity.ok(productService.getProductsByBrand(brand));
    }
    @GetMapping("/search")
    public ResponseEntity<List<Product>> searchProducts(@RequestParam String name){
        return ResponseEntity.ok(
                productService.searchProducts(name)
        );
    }

    @PostMapping("/combo")
    public ResponseEntity<ProductComboResponse> selectCombo(
            @Valid @RequestBody ProductComboRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                comboService.selectCombo(authentication.getName(), request)
        );
    }
}
