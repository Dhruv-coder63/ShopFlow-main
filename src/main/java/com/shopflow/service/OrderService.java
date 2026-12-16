package com.shopflow.service;

import com.shopflow.entity.*;
import com.shopflow.repository.CartRepository;
import com.shopflow.repository.OrderRepository;
import com.shopflow.repository.ProductRepository;
import com.shopflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final MongoTemplate mongoTemplate;
    @Transactional
    public Order placeOrder(String email) {

        // 1. Find user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        String userId = user.getId().toHexString();

        // 2. Find user's cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new RuntimeException("Cart not found"));

        if (cart.getItems() == null ||
                cart.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        // 3. Create order
        Order order = new Order();
        order.setUserId(userId);

        List<OrderItem> orderItems = new ArrayList<>();
        double totalAmount = 0;

        // 4. Process cart items
        for (CartItem cartItem : cart.getItems()) {

            if (!ObjectId.isValid(cartItem.getProductId())) {
                throw new IllegalArgumentException(
                        "Invalid product ID");
            }

            ObjectId productId = new ObjectId(cartItem.getProductId());
            int requestedQuantity = cartItem.getQuantity();

            Query stockQuery = new Query(
                    Criteria.where("_id").is(productId)
                            .and("quantity").gte(requestedQuantity)
            );

            Update stockUpdate = new Update()
                    .inc("quantity", -requestedQuantity);

            Product product = mongoTemplate.findAndModify(
                    stockQuery,
                    stockUpdate,
                    FindAndModifyOptions.options().returnNew(true),
                    Product.class
            );

            if (product == null) {
                throw new RuntimeException(
                        "Insufficient stock or product not found: " + productId
                );
            }

            // Create order item snapshot
            OrderItem item = new OrderItem(
                    product.getId().toHexString(),
                    product.getName(),
                    product.getPrice(),
                    cartItem.getQuantity()
            );

            orderItems.add(item);

            totalAmount +=
                    product.getPrice() * cartItem.getQuantity();
        }

        // 5. Set order details
        order.setItems(orderItems);
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setCreatedAt(Instant.now());

        // 6. Save order
        Order savedOrder = orderRepository.save(order);

        // 7. Clear cart after successful order save
        cart.getItems().clear();
        cartRepository.save(cart);

        return savedOrder;
    }

    // Get all orders of logged-in user
    public List<Order> getMyOrders(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        String userId = user.getId().toHexString();

        return orderRepository.findByUserId(userId);
    }
    // Get all orders for Admin Dashboard
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }


    public Order getOrderById(String email, String orderId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!ObjectId.isValid(orderId)) {
            throw new IllegalArgumentException("Invalid order ID");
        }

        Order order = orderRepository.findById(
                new ObjectId(orderId)
        ).orElseThrow(() ->
                new RuntimeException("Order not found"));

        // Check order belongs to logged-in user
        if (!order.getUserId().equals(user.getId().toHexString())) {
            throw new RuntimeException("You cannot access this order");
        }

        return order;
    }

    @Transactional
    public Order cancelOrder(String email, String orderId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!ObjectId.isValid(orderId)) {
            throw new IllegalArgumentException("Invalid order ID");
        }

        Order order = orderRepository.findById(
                new ObjectId(orderId)
        ).orElseThrow(() ->
                new RuntimeException("Order not found"));

        if (!order.getUserId().equals(user.getId().toHexString())) {
            throw new RuntimeException(
                    "You cannot cancel this order");
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new RuntimeException(
                    "Only pending orders can be cancelled");
        }

        // Restore product stock
        for (OrderItem item : order.getItems()) {

            Product product = productRepository.findById(
                    new ObjectId(item.getProductId())
            ).orElseThrow(() ->
                    new RuntimeException("Product not found"));

            product.setQuantity(
                    product.getQuantity() + item.getQuantity()
            );

            productRepository.save(product);
        }

        // Update order status
        order.setStatus(OrderStatus.CANCELLED);

        return orderRepository.save(order);
    }

    public Order updateOrderStatus(
            String orderId, OrderStatus status) {

        if (!ObjectId.isValid(orderId)) {
            throw new IllegalArgumentException("Invalid order ID");
        }

        Order order = orderRepository.findById(
                new ObjectId(orderId)
        ).orElseThrow(() ->
                new RuntimeException("Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new RuntimeException(
                    "Cancelled order cannot be updated");
        }

        if (status == null || status == OrderStatus.PENDING ||
                status == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Invalid status update");
        }

        order.setStatus(status);

        return orderRepository.save(order);
    }


}
