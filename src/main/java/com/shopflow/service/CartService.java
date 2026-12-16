package com.shopflow.service;

import com.shopflow.entity.Cart;
import com.shopflow.entity.CartItem;
import com.shopflow.entity.Product;
import com.shopflow.entity.User;
import com.shopflow.repository.CartRepository;
import com.shopflow.repository.ProductRepository;
import com.shopflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class CartService {
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private User getUser(String email){
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usr not found"));
    }
    private Cart getOrCreateCart(String userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setUserId(userId);
                    cart.setItems(new ArrayList<>());
                    return cart;
                });
    }
    private Product getProduct(String productId) {

        if (!ObjectId.isValid(productId)) {
            throw new IllegalArgumentException(
                    "Invalid product ID");
        }

        return productRepository.findById(
                new ObjectId(productId)
        ).orElseThrow(() ->
                new RuntimeException("Product not found"));
    }
    public Cart addToCart(
            String email, String productId, Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        User user = getUser(email);
        Product product = getProduct(productId);

        if (product.getQuantity() == null ||
                product.getQuantity() < quantity) {
            throw new IllegalArgumentException(
                    "Insufficient product stock");
        }
        Cart cart = getOrCreateCart(user.getId().toHexString());

        CartItem existingItem = cart.getItems()
                .stream()
                .filter(item ->
                        item.getProductId().equals(productId))
                .findFirst()
                .orElse(null);
        if (existingItem != null) {

            int newQuantity =
                    existingItem.getQuantity() + quantity;

            if (newQuantity > product.getQuantity()) {
                throw new IllegalArgumentException(
                        "Insufficient product stock");
            }

            existingItem.setQuantity(newQuantity);

        } else {

            CartItem item = new CartItem(
                    productId,
                    product.getName(),
                    product.getPrice(),
                    quantity
            );

            cart.getItems().add(item);
        }

        return cartRepository.save(cart);
    }

    public Cart getCart(String email) {

        User user = getUser(email);

        return getOrCreateCart(user.getId().toHexString());
    }

    public Cart updateQuantity(
            String email, String productId, Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }
        User user = getUser(email);
        Product product = getProduct(productId);

        if (product.getQuantity() == null ||
                quantity > product.getQuantity()) {
            throw new IllegalArgumentException(
                    "Insufficient product stock");
        }
        Cart cart = getOrCreateCart(user.getId().toHexString());

        CartItem item = cart.getItems()
                .stream()
                .filter(i ->
                        i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Product not found in cart"));

        item.setQuantity(quantity);

        return cartRepository.save(cart);
    }
    public Cart removeItem(String email, String productId) {

        User user = getUser(email);

        Cart cart = getOrCreateCart(user.getId().toHexString());

        boolean removed = cart.getItems()
                .removeIf(item ->
                        item.getProductId().equals(productId));

        if (!removed) {
            throw new RuntimeException(
                    "Product not found in cart");
        }

        return cartRepository.save(cart);
    }
    public Cart clearCart(String email) {

        User user = getUser(email);

        Cart cart = getOrCreateCart(user.getId().toHexString());

        cart.getItems().clear();

        return cartRepository.save(cart);
    }
}
