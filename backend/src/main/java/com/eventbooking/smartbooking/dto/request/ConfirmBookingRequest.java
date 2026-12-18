package com.eventbooking.smartbooking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload to confirm a pending booking via simulated payment.
 */
public class ConfirmBookingRequest {

    @NotBlank(message = "Payment method is required")
    @Size(max = 30, message = "Payment method must be at most 30 characters")
    private String paymentMethod;

    // Optional flag so learners and tests can simulate a declined payment cleanly.
    private boolean simulateFailure = false;

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public boolean isSimulateFailure() {
        return simulateFailure;
    }

    public void setSimulateFailure(boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }
}
