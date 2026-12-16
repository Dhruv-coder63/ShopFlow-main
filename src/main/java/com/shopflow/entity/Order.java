package com.shopflow.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "orders")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Order {

    @JsonSerialize(using = ToStringSerializer.class)
    @Id
    private ObjectId id;

    private String userId;

    private List<OrderItem> items = new ArrayList<>();

    private Double totalAmount;

    private OrderStatus status;

    private PaymentStatus paymentStatus;

    private Instant createdAt;

}