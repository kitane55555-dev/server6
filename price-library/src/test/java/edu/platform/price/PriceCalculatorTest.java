package edu.platform.price;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PriceCalculatorTest {

    private final PriceCalculator calculator = new PriceCalculator();

    @Test
    void shouldReturnOriginalPriceWhenDiscountIsZero() {
        BigDecimal result = calculator.calculateDiscountedPrice(
                new BigDecimal("5000"),
                new BigDecimal("0")
        );

        assertEquals(new BigDecimal("5000.00"), result);
    }

    @Test
    void shouldCalculateTenPercentDiscount() {
        BigDecimal result = calculator.calculateDiscountedPrice(
                new BigDecimal("5000"),
                new BigDecimal("10")
        );

        assertEquals(new BigDecimal("4500.00"), result);
    }

    @Test
    void shouldReturnZeroWhenDiscountIsOneHundredPercent() {
        BigDecimal result = calculator.calculateDiscountedPrice(
                new BigDecimal("5000"),
                new BigDecimal("100")
        );

        assertEquals(new BigDecimal("0.00"), result);
    }

    @Test
    void shouldRejectNegativeDiscount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateDiscountedPrice(
                        new BigDecimal("5000"),
                        new BigDecimal("-1")
                )
        );
    }

    @Test
    void shouldRejectDiscountAboveOneHundred() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateDiscountedPrice(
                        new BigDecimal("5000"),
                        new BigDecimal("101")
                )
        );
    }
}