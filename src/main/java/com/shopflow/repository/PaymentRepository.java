package com.shopflow.repository;

import com.shopflow.entity.Payment;
import com.shopflow.entity.PaymentStatus;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends MongoRepository<Payment, ObjectId> {
    List<Payment> findByUserId(String userId);
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    Optional<Payment> findFirstByOrderIdOrderByCreatedAtDesc(String orderId);
    Optional<Payment> findFirstByOrderIdAndStatusOrderByCreatedAtDesc(
            String orderId,
            PaymentStatus status
    );
}
