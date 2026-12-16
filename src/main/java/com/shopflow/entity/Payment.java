package com.shopflow.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "payments")
public class Payment {
    @Id
    private ObjectId id;

    private String userId;

    private String orderId;

    private Double amount;

    private String currency;

    private PaymentStatus status;

    private String razorpayOrderId;

    private String razorpayPaymentId;

    private Instant createdAt;


}
