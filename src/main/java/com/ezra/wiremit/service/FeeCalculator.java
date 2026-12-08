package com.ezra.wiremit.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Service
public class FeeCalculator {

    private static final BigDecimal FEE_RATE = new BigDecimal("0.03");
    private static final BigDecimal MINIMUM_FEE = new BigDecimal("2.00");
    private static final int MONEY_SCALE = 2;

    public  static BigDecimal calculateFee (BigDecimal amount){
        Objects.requireNonNull(amount, "amount must not be null");

        BigDecimal percentageFee = amount.multiply(FEE_RATE)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

        return percentageFee.max(MINIMUM_FEE);
    }

    public BigDecimal calculateTotal (BigDecimal amount){
        Objects.requireNonNull(amount, "amount must not be null");

        return amount.add(calculateFee(amount))
                .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
    }
}
