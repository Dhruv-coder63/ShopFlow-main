package com.shopflow.controller;

import com.shopflow.entity.Order;
import com.shopflow.entity.OrderStatus;
import com.shopflow.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public Order placeOrder(Authentication authentication){
        return orderService.placeOrder(authentication.getName());
    }

    @GetMapping
    public List<Order> getMyOrders(Authentication authentication){
        return orderService.getMyOrders(authentication.getName());

    }
    // Get all orders (Admin only)
    @GetMapping("/all")
    public List<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    @GetMapping("/{orderId}")
    public Order getOrderById(
            Authentication authentication,
            @PathVariable String orderId) {

        return orderService.getOrderById(
                authentication.getName(),
                orderId
        );
    }

    @PutMapping("/{orderId}/cancel")
    public Order cancelOrder(
            Authentication authentication,
            @PathVariable String orderId) {

        return orderService.cancelOrder(
                authentication.getName(),
                orderId
        );
    }

    @PutMapping("/{orderId}/status")
    public Order updateOrderStatus(
            @PathVariable String orderId,
            @RequestParam OrderStatus status) {

        return orderService.updateOrderStatus(
                orderId, status
        );
    }

}
