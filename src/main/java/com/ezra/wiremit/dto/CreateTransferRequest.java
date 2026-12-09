package com.ezra.wiremit.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateTransferRequest(
        @NotNull(message = "customerId is required")
        @Positive(message = "customerId must be positive")
        Long customerId,

        @NotNull(message = "recipientId is required")
        @Positive(message = "recipientId must be positive")
        Long recipientId,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "10.00", message = "amount must be at least 10.00")
        @DecimalMax(value = "1000.00", message = "amount must not exceed 1000.00")
        @Digits(integer = 10, fraction = 2, message = "amount must have no more than 2 decimal places")
        BigDecimal amount
) {
}
