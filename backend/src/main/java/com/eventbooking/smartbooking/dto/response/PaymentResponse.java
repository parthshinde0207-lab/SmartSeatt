package com.eventbooking.smartbooking.dto.response;

import com.eventbooking.smartbooking.entity.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payment summary attached to a confirmed or refunded booking.
 */
public class PaymentResponse {

    private Long id;
    private String paymentMethod;
    private String transactionId;
    private BigDecimal amount;
    private PaymentStatus status;
    private Instant paidAt;

    public PaymentResponse(
        Long id,
        String paymentMethod,
        String transactionId,
        BigDecimal amount,
        PaymentStatus status,
        Instant paidAt
    ) {
        this.id = id;
        this.paymentMethod = paymentMethod;
        this.transactionId = transactionId;
        this.amount = amount;
        this.status = status;
        this.paidAt = paidAt;
    }

    public Long getId() {
        return id;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getPaidAt() {
        return paidAt;
    }
}
