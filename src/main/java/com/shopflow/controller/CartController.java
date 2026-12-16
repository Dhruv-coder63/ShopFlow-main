package com.shopflow.controller;

import com.shopflow.dto.AddToCartRequest;
import com.shopflow.dto.UpdateCartRequest;
import com.shopflow.entity.Cart;
import com.shopflow.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;
    @PostMapping("/items")
    public ResponseEntity<Cart> addToCart(
            @Valid @RequestBody AddToCartRequest request,
            Authentication authentication) {

        Cart cart = cartService.addToCart(
                authentication.getName(),
                request.getProductId(),
                request.getQuantity()
        );

        return ResponseEntity.ok(cart);
    }
    @GetMapping
    public ResponseEntity<Cart> getCart(
            Authentication authentication) {

        return ResponseEntity.ok(
                cartService.getCart(authentication.getName())
        );
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<Cart> updateQuantity(
            @PathVariable String productId,
            @Valid @RequestBody UpdateCartRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                cartService.updateQuantity(
                        authentication.getName(),
                        productId,
                        request.getQuantity()
                )
        );
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<Cart> removeItem(
            @PathVariable String productId,
            Authentication authentication) {

        return ResponseEntity.ok(
                cartService.removeItem(
                        authentication.getName(),
                        productId
                )
        );
    }

    @DeleteMapping
    public ResponseEntity<Cart> clearCart(
            Authentication authentication) {

        return ResponseEntity.ok(
                cartService.clearCart(authentication.getName())
        );
    }

}
