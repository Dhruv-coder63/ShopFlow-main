package com.shopflow.dto;

import lombok.Data;

@Data
public class PaymentFailureRequest {

    private String razorpayOrderId;
    private String razorpayPaymentId;
}