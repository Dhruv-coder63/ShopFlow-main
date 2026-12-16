package com.shopflow.controller;

import com.razorpay.RazorpayException;
import com.shopflow.dto.PaymentFailureRequest;
import com.shopflow.dto.PaymentVerificationRequest;
import com.shopflow.entity.Payment;
import com.shopflow.service.PaymentService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create/{orderId}")
    public Payment createPayment( Authentication authentication,
                                  @PathVariable String orderId) throws RazorpayException {
        String email = authentication.getName();
        return paymentService.createPayment(email,orderId);
    }

    @PostMapping("/verify")
    public Payment verifyPayment(
            Authentication authentication,
            @RequestBody PaymentVerificationRequest request)
            throws RazorpayException {

        String email = authentication.getName();

        return paymentService.verifyPayment(email, request);
    }

    @PostMapping("/failure")
    public Payment handlePaymentFailure(
            Authentication authentication,
            @RequestBody PaymentFailureRequest request
    ) throws RazorpayException {

        String email = authentication.getName();

        return paymentService.handlePaymentFailure(email, request);
    }
    @GetMapping("/order/{orderId}")
    public Payment getPaymentByOrderId(
            Authentication authentication,
            @PathVariable String orderId) {

        String email = authentication.getName();

        return paymentService.getPaymentByOrderId(email, orderId);
    }

}
