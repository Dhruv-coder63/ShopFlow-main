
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
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SalesAnalyticsService {

    private final OrderRepository orderRepository;

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    // Detect sales analytics questions.
    public boolean isAnalyticsQuery(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        String text = message.toLowerCase();

        return text.contains("revenue")
                || text.contains("sales")
                || text.contains("sales report")
                || text.contains("analytics")
                || text.contains("total orders")
                || text.contains("how many orders")
                || text.contains("pending orders")
                || text.contains("cancelled orders")
                || text.contains("canceled orders")
                || text.contains("completed orders")
                || text.contains("delivered orders")
                || text.contains("best selling")
                || text.contains("bestselling")
                || text.contains("average order value")
                || text.contains("recent orders")
                || text.contains("monthly sales")
                || text.contains("today's revenue")
                || text.contains("today revenue");
    }

    // Only successfully paid and non-cancelled orders count as revenue.
    private boolean isRevenueOrder(Order order) {

        return order.getPaymentStatus() == PaymentStatus.SUCCESS
                && order.getStatus() != OrderStatus.CANCELLED;
    }

    private double getRevenue(List<Order> orders) {

        return orders.stream()
                .filter(this::isRevenueOrder)
                .mapToDouble(order ->
                        order.getTotalAmount() != null
                                ? order.getTotalAmount()
                                : 0.0
                )
                .sum();
    }

    // Generate complete admin sales report.
    public String generateReport() {

        List<Order> orders = orderRepository.findAll();

        if (orders.isEmpty()) {
            return "No orders found. Sales analytics are currently unavailable.";
        }

        List<Order> paidOrders = orders.stream()
                .filter(this::isRevenueOrder)
                .toList();

        double totalRevenue = getRevenue(orders);

        long totalOrders = orders.size();

        long pendingOrders = orders.stream()
                .filter(order ->
                        order.getStatus() == OrderStatus.PENDING)
                .count();

        long cancelledOrders = orders.stream()
                .filter(order ->
                        order.getStatus() == OrderStatus.CANCELLED)
                .count();

        long completedOrders = orders.stream()
                .filter(order ->
                        order.getStatus() == OrderStatus.DELIVERED)
                .count();

        // Today's revenue using Indian Standard Time.
        LocalDate today = LocalDate.now(INDIA_ZONE);

        Instant todayStart = today.atStartOfDay(INDIA_ZONE)
                .toInstant();

        Instant tomorrowStart = today.plusDays(1)
                .atStartOfDay(INDIA_ZONE)
                .toInstant();

        double todayRevenue = paidOrders.stream()
                .filter(order -> order.getCreatedAt() != null)
                .filter(order ->
                        !order.getCreatedAt().isBefore(todayStart)
                                && order.getCreatedAt().isBefore(tomorrowStart))
                .mapToDouble(order ->
                        order.getTotalAmount() != null
                                ? order.getTotalAmount()
                                : 0.0
                )
                .sum();

        // Current month's revenue.
        YearMonth currentMonth = YearMonth.now(INDIA_ZONE);

        Instant monthStart = currentMonth.atDay(1)
                .atStartOfDay(INDIA_ZONE)
                .toInstant();

        Instant nextMonthStart = currentMonth.plusMonths(1)
                .atDay(1)
                .atStartOfDay(INDIA_ZONE)
                .toInstant();

        double monthlyRevenue = paidOrders.stream()
                .filter(order -> order.getCreatedAt() != null)
                .filter(order ->
                        !order.getCreatedAt().isBefore(monthStart)
                                && order.getCreatedAt().isBefore(nextMonthStart))
                .mapToDouble(order ->
                        order.getTotalAmount() != null
                                ? order.getTotalAmount()
                                : 0.0
                )
                .sum();

        // Average order value.
        double averageOrderValue = paidOrders.isEmpty()
                ? 0.0
                : totalRevenue / paidOrders.size();

        // Best-selling product by total quantity sold.
        Map<String, Integer> productSales = new HashMap<>();

        for (Order order : paidOrders) {

            if (order.getItems() == null) {
                continue;
            }

            for (OrderItem item : order.getItems()) {

                if (item.getProductName() == null
                        || item.getQuantity() == null) {
                    continue;
                }

                productSales.merge(
                        item.getProductName(),
                        item.getQuantity(),
                        Integer::sum
                );
            }
        }

        String bestSellingProduct = productSales.entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .map(entry ->
                        entry.getKey() + " (" + entry.getValue() + " units sold)"
                )
                .orElse("No paid product sales yet.");

        // Five most recent orders.
        StringBuilder recentOrders = new StringBuilder();

        orders.stream()
                .sorted(Comparator.comparing(
                        Order::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .limit(5)
                .forEach(order -> recentOrders
                        .append("\nOrder ID: ")
                        .append(order.getId())
                        .append(" | Amount: ₹")
                        .append(order.getTotalAmount())
                        .append(" | Order Status: ")
                        .append(order.getStatus())
                        .append(" | Payment Status: ")
                        .append(order.getPaymentStatus())
                        .append(" | Date: ")
                        .append(order.getCreatedAt() != null
                                ? DATE_FORMAT.format(
                                order.getCreatedAt()
                                        .atZone(INDIA_ZONE))
                                : "Not available")
                );

        return """
                SHOPFLOW - SALES & REVENUE ANALYTICS

                REVENUE SUMMARY
                Total Sales Revenue: ₹%.2f
                Today's Revenue: ₹%.2f
                Current Month Revenue: ₹%.2f
                Average Order Value: ₹%.2f

                ORDER SUMMARY
                Total Orders: %d
                Successfully Paid Orders: %d
                Pending Orders: %d
                Cancelled Orders: %d
                Completed (Delivered) Orders: %d

                PRODUCT PERFORMANCE
                Best-Selling Product: %s

                FIVE MOST RECENT ORDERS
                %s

                Note: Revenue includes successfully paid,
                non-cancelled orders only.
                Today's and monthly revenue are calculated
                using order creation dates in Indian Standard Time.
                """.formatted(
                totalRevenue,
                todayRevenue,
                monthlyRevenue,
                averageOrderValue,
                totalOrders,
                paidOrders.size(),
                pendingOrders,
                cancelledOrders,
                completedOrders,
                bestSellingProduct,
                recentOrders
        );
    }
}
