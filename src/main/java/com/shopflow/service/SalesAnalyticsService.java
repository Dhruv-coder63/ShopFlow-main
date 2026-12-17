
package com.shopflow.service;

import com.shopflow.entity.Order;
import com.shopflow.entity.OrderItem;
import com.shopflow.entity.OrderStatus;
import com.shopflow.entity.PaymentStatus;
import com.shopflow.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SalesAnalyticsService {

    private final OrderRepository orderRepository;

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
                    .withZone(ZONE);

    // Identify sales and order analytics questions.
    public boolean isAnalyticsQuery(String message) {

        String text = message.toLowerCase();

        return text.contains("revenue")
                || text.contains("sales")
                || text.contains("total orders")
                || text.contains("how many orders")
                || text.contains("pending orders")
                || text.contains("cancelled orders")
                || text.contains("canceled orders")
                || text.contains("completed orders")
                || text.contains("delivered orders")
                || text.contains("best selling")
                || text.contains("best-selling")
                || text.contains("top selling")
                || text.contains("recent orders")
                || text.contains("average order")
                || text.contains("order value")
                || text.contains("aov");
    }

    // Generate complete sales analytics report.
    public String generateReport() {

        List<Order> allOrders = orderRepository.findAll();

        List<Order> revenueOrders = allOrders.stream()
                .filter(this::isRevenueEligible)
                .toList();

        double totalRevenue = calculateRevenue(revenueOrders);

        long pendingOrders = countByStatus(
                allOrders, OrderStatus.PENDING
        );

        long cancelledOrders = countByStatus(
                allOrders, OrderStatus.CANCELLED
        );

        long completedOrders = countByStatus(
                allOrders, OrderStatus.DELIVERED
        );

        LocalDate today = LocalDate.now(ZONE);

        LocalDate firstDayOfMonth = today.withDayOfMonth(1);

        double todayRevenue = revenueOrders.stream()
                .filter(order -> isOnDate(order, today))
                .mapToDouble(this::getOrderAmount)
                .sum();

        double monthlyRevenue = revenueOrders.stream()
                .filter(order -> isOnOrAfterDate(
                        order, firstDayOfMonth
                ))
                .mapToDouble(this::getOrderAmount)
                .sum();

        double averageOrderValue = revenueOrders.isEmpty()
                ? 0.0
                : totalRevenue / revenueOrders.size();

        String bestSellingProduct =
                getBestSellingProduct(revenueOrders);

        String recentOrders = getRecentOrders(allOrders);

        return """
                SHOPFLOW SALES & REVENUE ANALYTICS

                1. TOTAL SALES REVENUE
                ₹%.2f

                2. TOTAL ORDERS
                %d

                3. PENDING ORDERS
                %d

                4. CANCELLED ORDERS
                %d

                5. COMPLETED ORDERS (DELIVERED)
                %d

                6. TODAY'S REVENUE
                ₹%.2f

                7. THIS MONTH'S REVENUE
                ₹%.2f

                8. BEST-SELLING PRODUCT
                %s

                9. AVERAGE ORDER VALUE
                ₹%.2f

                10. RECENT ORDERS
                %s

                REVENUE CALCULATION:
                - Only successfully paid orders are included.
                - Refunded payments are excluded.
                - Cancelled orders are excluded.
                - Revenue is calculated using the order total amount.
                - All dates use India Standard Time.
                """.formatted(
                totalRevenue,
                allOrders.size(),
                pendingOrders,
                cancelledOrders,
                completedOrders,
                todayRevenue,
                monthlyRevenue,
                bestSellingProduct,
                averageOrderValue,
                recentOrders
        );
    }

    // Only successfully paid, non-cancelled orders count as revenue.
    private boolean isRevenueEligible(Order order) {

        return order != null
                && order.getPaymentStatus() == PaymentStatus.SUCCESS
                && order.getPaymentStatus() != PaymentStatus.REFUNDED
                && order.getStatus() != OrderStatus.CANCELLED;
    }

    private double calculateRevenue(List<Order> orders) {

        return orders.stream()
                .mapToDouble(this::getOrderAmount)
                .sum();
    }

    private double getOrderAmount(Order order) {

        return order.getTotalAmount() == null
                ? 0.0
                : order.getTotalAmount();
    }

    private long countByStatus(
            List<Order> orders,
            OrderStatus status
    ) {

        return orders.stream()
                .filter(order -> order.getStatus() == status)
                .count();
    }

    private boolean isOnDate(Order order, LocalDate date) {

        if (order.getCreatedAt() == null) {
            return false;
        }

        return order.getCreatedAt()
                .atZone(ZONE)
                .toLocalDate()
                .equals(date);
    }

    private boolean isOnOrAfterDate(
            Order order,
            LocalDate date
    ) {

        if (order.getCreatedAt() == null) {
            return false;
        }

        LocalDate orderDate = order.getCreatedAt()
                .atZone(ZONE)
                .toLocalDate();

        return !orderDate.isBefore(date);
    }

    // Find the product with the highest sold quantity.
    private String getBestSellingProduct(List<Order> orders) {

        Map<String, Integer> productSales = orders.stream()
                .filter(order -> order.getItems() != null)
                .flatMap(order -> order.getItems().stream())
                .filter(Objects::nonNull)
                .filter(item -> item.getProductName() != null)
                .filter(item -> item.getQuantity() != null)
                .collect(Collectors.groupingBy(
                        OrderItem::getProductName,
                        Collectors.summingInt(OrderItem::getQuantity)
                ));

        return productSales.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(entry -> entry.getKey()
                        + " | Units Sold: "
                        + entry.getValue())
                .orElse("No successfully paid product sales found.");
    }

    // Show the latest five orders.
    private String getRecentOrders(List<Order> orders) {

        List<Order> recentOrders = orders.stream()
                .sorted(
                        Comparator.comparing(
                                Order::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder()
                                )
                        )
                )
                .limit(5)
                .toList();

        if (recentOrders.isEmpty()) {
            return "No orders found.";
        }

        return recentOrders.stream()
                .map(order -> String.format(
                        "Order ID: %s | Amount: ₹%.2f | Order Status: %s | Payment Status: %s | Date: %s",
                        order.getId(),
                        getOrderAmount(order),
                        order.getStatus(),
                        order.getPaymentStatus(),
                        order.getCreatedAt() != null
                                ? DATE_FORMAT.format(order.getCreatedAt())
                                : "Unknown"
                ))
                .collect(Collectors.joining("\n"));
    }
}
