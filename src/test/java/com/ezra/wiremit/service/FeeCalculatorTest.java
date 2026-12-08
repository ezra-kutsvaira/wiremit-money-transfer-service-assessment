package com.ezra.wiremit.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class FeeCalculatorTest {

    private final FeeCalculator calculator = new FeeCalculator();

    @ParameterizedTest
    @CsvSource({
            "10.00, 2.00, 12.00",
            "50.00, 2.00, 52.00",
            "66.67, 2.00, 68.67",
            "100.00, 3.00, 103.00",
            "1000.00, 30.00, 1030.00"
    })
    void calculatesAssessmentFeesAndTotals(String amount, String expectedFee, String expectedTotal) {
        BigDecimal value = new BigDecimal(amount);

        assertMoneyEquals(expectedFee, calculator.calculateFee(value));
        assertMoneyEquals(expectedTotal, calculator.calculateTotal(value));
    }

    @ParameterizedTest
    @CsvSource({
            "66.66, 2.00",
            "66.67, 2.00",
            "66.68, 2.00",
            "66.84, 2.01"
    })
    void handlesAmountsAroundMinimumFeeThreshold(String amount, String expectedFee) {
        assertMoneyEquals(expectedFee, calculator.calculateFee(new BigDecimal(amount)));
    }

    @ParameterizedTest
    @CsvSource({
            "100.50, 3.02",
            "83.50, 2.51",
            "100.17, 3.01"
    })
    void roundsFractionalCentsHalfUp(String amount, String expectedFee) {
        BigDecimal fee = calculator.calculateFee(new BigDecimal(amount));

        assertMoneyEquals(expectedFee, fee);
        assertEquals(2, fee.scale());
    }

    @Test
    void returnsFeeAndTotalWithTwoDecimalPlaces() {

        BigDecimal amount = new BigDecimal("100.00");

        assertEquals(2, calculator.calculateFee(amount).scale());
        assertEquals(2, calculator.calculateTotal(amount).scale());
    }

    @Test
    void rejectsNullAmount() {
        assertThrows(
                NullPointerException.class,
                () -> calculator.calculateFee(null)
        );
        assertThrows(
                NullPointerException.class,
                () -> calculator.calculateTotal(null)
        );
    }

    private static void assertMoneyEquals(String expected, BigDecimal actual) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                () -> "Expected " + expected + " but got " + actual
        );
    }
}
