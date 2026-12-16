package com.shopflow.service;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.shopflow.dto.PaymentFailureRequest;
import com.shopflow.dto.PaymentVerificationRequest;
import com.shopflow.entity.*;
import com.shopflow.repository.OrderRepository;
import com.shopflow.repository.PaymentRepository;
import com.shopflow.repository.UserRepository;
import org.bson.types.ObjectId;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final RazorpayClient razorpayClient;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;

    public PaymentService(RazorpayClient razorpayClient, OrderRepository orderRepository, PaymentRepository paymentRepository, UserRepository userRepository, MongoTemplate mongoTemplate) {
        this.razorpayClient = razorpayClient;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public Payment createPayment(String email,String orderId) throws RazorpayException {

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            if (!ObjectId.isValid(orderId)) {
                throw new RuntimeException("Invalid order ID");
            }

            Order order = orderRepository.findById(new ObjectId(orderId))
                    .orElseThrow(() -> new RuntimeException("Order not found"));

            String userId = user.getId().toHexString();

            if (!order.getUserId().equals(userId)) {
                throw new RuntimeException("Unauthorized order access");
            }
        // Prevent payment for already paid orders
        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            throw new RuntimeException("Order is already paid");
        }
        Payment existingPayment = paymentRepository
                .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(
                        orderId,
                        PaymentStatus.PENDING
                )
                .orElse(null);

        if (existingPayment != null) {
            return existingPayment;
        }

// Prevent payment for cancelled orders
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new RuntimeException("Cannot pay for cancelled order");
        }

            if (order.getTotalAmount() == null ||
                    order.getTotalAmount() <= 0) {
                throw new RuntimeException("Invalid order amount");
            }

            long amountInPaise =
                    Math.round(order.getTotalAmount() * 100);

            JSONObject options = new JSONObject();
            options.put("amount", amountInPaise);
            options.put("currency", "INR");
            options.put("receipt", orderId);

            com.razorpay.Order razorpayOrder =
                    razorpayClient.orders.create(options);

            Payment payment = new Payment();

            payment.setUserId(userId);
            payment.setOrderId(orderId);
            payment.setAmount(order.getTotalAmount());
            payment.setCurrency("INR");
            payment.setStatus(PaymentStatus.PENDING);
            payment.setRazorpayOrderId(
                    razorpayOrder.get("id"));
            payment.setCreatedAt(Instant.now());

            return paymentRepository.save(payment);

    }

    @Value("${razorpay.key-secret}")
    private String razorpayKeySecret;

    public boolean verifySignature(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature) {

        try {
            String payload = razorpayOrderId + "|" + razorpayPaymentId;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKeySpec = new SecretKeySpec(
                    razorpayKeySecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(secretKeySpec);

            byte[] hash = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            StringBuilder generatedSignature = new StringBuilder();

            for (byte b : hash) {
                generatedSignature.append(
                        String.format("%02x", b & 0xff)
                );
            }

            return MessageDigest.isEqual(
                    generatedSignature.toString().getBytes(StandardCharsets.UTF_8),
                    razorpaySignature.getBytes(StandardCharsets.UTF_8)
            );

        } catch (Exception e) {
            throw new RuntimeException("Payment signature verification failed", e);
        }
    }

    @Transactional
    public Payment verifyPayment(
            String email,
            PaymentVerificationRequest request) throws RazorpayException{

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Payment payment = paymentRepository
                .findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        String userId = user.getId().toHexString();

        if (!payment.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized payment access");
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new RuntimeException("Payment is not pending");
        }

        boolean isValid = verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );

        if (!isValid) {
            throw new RuntimeException("Invalid payment signature");
        }


// Fetch actual payment details from Razorpay
        com.razorpay.Payment razorpayPayment =
                razorpayClient.payments.fetch(
                        request.getRazorpayPaymentId()
                );

// Verify Razorpay Order ID
        String fetchedOrderId =
                String.valueOf((Object) razorpayPayment.get("order_id"));

        if (!request.getRazorpayOrderId().equals(fetchedOrderId)) {
            throw new RuntimeException("Razorpay Order ID mismatch");
        }

// Verify payment amount
        Object amountValue = razorpayPayment.get("amount");

        long fetchedAmount = ((Number) amountValue).longValue();

        long expectedAmount = Math.round(payment.getAmount() * 100);

        if (fetchedAmount != expectedAmount) {
            throw new RuntimeException("Payment amount mismatch");
        }

// Verify currency
        String fetchedCurrency =
                String.valueOf((Object) razorpayPayment.get("currency"));

        if (!"INR".equals(fetchedCurrency)) {
            throw new RuntimeException("Invalid payment currency");
        }

// Verify actual payment status
        String razorpayStatus =
                String.valueOf((Object) razorpayPayment.get("status"));

        if (!"captured".equals(razorpayStatus)) {
            throw new RuntimeException(
                    "Payment is not captured. Current status: " + razorpayStatus
            );
        }

// Update payment only after all checks pass
        Query paymentQuery = new Query(
                Criteria.where("_id").is(payment.getId())
                        .and("status").is(PaymentStatus.PENDING)
        );

        Update paymentUpdate = new Update()
                .set("razorpayPaymentId", request.getRazorpayPaymentId())
                .set("status", PaymentStatus.SUCCESS);

        Payment savedPayment = mongoTemplate.findAndModify(
                paymentQuery,
                paymentUpdate,
                FindAndModifyOptions.options().returnNew(true),
                Payment.class
        );

        if (savedPayment == null) {
            throw new RuntimeException(
                    "Payment already processed or no longer pending"
            );
        }

// Update ShopFlow order
        Order order = orderRepository.findById(
                new ObjectId(payment.getOrderId())
        ).orElseThrow(() -> new RuntimeException("Order not found"));

        order.setPaymentStatus(PaymentStatus.SUCCESS);
        order.setStatus(OrderStatus.CONFIRMED);

        orderRepository.save(order);

        return savedPayment;
    }
    @Transactional
    public Payment handlePaymentFailure(
            String email,
            PaymentFailureRequest request) throws RazorpayException {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Payment payment = paymentRepository
                .findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        String userId = user.getId().toHexString();

        if (!payment.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized payment access");
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new RuntimeException("Payment is not pending");
        }

        com.razorpay.Payment razorpayPayment =
                razorpayClient.payments.fetch(
                        request.getRazorpayPaymentId()
                );

        String fetchedOrderId =
                String.valueOf((Object) razorpayPayment.get("order_id"));

        if (!request.getRazorpayOrderId().equals(fetchedOrderId)) {
            throw new RuntimeException("Razorpay Order ID mismatch");
        }

        long fetchedAmount =
                ((Number) razorpayPayment.get("amount")).longValue();

        long expectedAmount =
                Math.round(payment.getAmount() * 100);

        if (fetchedAmount != expectedAmount) {
            throw new RuntimeException("Payment amount mismatch");
        }

        String currency =
                String.valueOf((Object) razorpayPayment.get("currency"));

        if (!"INR".equals(currency)) {
            throw new RuntimeException("Invalid currency");
        }

        String status =
                String.valueOf((Object) razorpayPayment.get("status"));

        if (!"failed".equals(status)) {
            throw new RuntimeException("Payment is not actually failed");
        }

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setStatus(PaymentStatus.FAILED);

        Payment savedPayment = paymentRepository.save(payment);

        Order order = orderRepository.findById(
                new ObjectId(payment.getOrderId())
        ).orElseThrow(() -> new RuntimeException("Order not found"));

        order.setPaymentStatus(PaymentStatus.FAILED);
        orderRepository.save(order);

        return savedPayment;
    }
    public Payment getPaymentByOrderId(String email, String orderId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!ObjectId.isValid(orderId)) {
            throw new RuntimeException("Invalid order ID");
        }

        Order order = orderRepository.findById(new ObjectId(orderId))
                .orElseThrow(() -> new RuntimeException("Order not found"));

        String userId = user.getId().toHexString();

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized order access");
        }

        return paymentRepository
                .findFirstByOrderIdOrderByCreatedAtDesc(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
    }

    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;

    public boolean verifyWebhookSignature(
            String payload,
            String signature) {

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKeySpec = new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(secretKeySpec);

            byte[] hash = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            String generatedSignature = HexFormat.of().formatHex(hash);

            return MessageDigest.isEqual(
                    generatedSignature.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8)
            );

        } catch (Exception e) {
            throw new RuntimeException("Webhook signature verification failed", e);
        }
    }

    @Transactional
    public void handleWebhook(String payload, String signature) {

        if (!verifyWebhookSignature(payload, signature)) {
            throw new RuntimeException("Invalid webhook signature");
        }

        JSONObject event = new JSONObject(payload);

        String eventType = event.optString("event");

        if (!"payment.captured".equals(eventType)) {
            return;
        }

        JSONObject paymentEntity = event
                .getJSONObject("payload")
                .getJSONObject("payment")
                .getJSONObject("entity");

        String razorpayOrderId = paymentEntity.getString("order_id");
        String razorpayPaymentId = paymentEntity.getString("id");

        Payment payment = paymentRepository
                .findByRazorpayOrderId(razorpayOrderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return;
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            return;
        }

        long amount = paymentEntity.getLong("amount");
        long expectedAmount = Math.round(payment.getAmount() * 100);

        if (amount != expectedAmount) {
            throw new RuntimeException("Webhook amount mismatch");
        }

        if (!"INR".equals(paymentEntity.getString("currency"))) {
            throw new RuntimeException("Invalid webhook currency");
        }

        Query query = new Query(
                Criteria.where("_id").is(payment.getId())
                        .and("status").is(PaymentStatus.PENDING)
        );

        Update update = new Update()
                .set("razorpayPaymentId", razorpayPaymentId)
                .set("status", PaymentStatus.SUCCESS);

        Payment savedPayment = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Payment.class
        );

        if (savedPayment == null) {
            return;
        }

        Order order = orderRepository.findById(
                new ObjectId(payment.getOrderId())
        ).orElseThrow(() -> new RuntimeException("Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new RuntimeException("Order is cancelled");
        }

        order.setPaymentStatus(PaymentStatus.SUCCESS);
        order.setStatus(OrderStatus.CONFIRMED);

        orderRepository.save(order);
    }


}
