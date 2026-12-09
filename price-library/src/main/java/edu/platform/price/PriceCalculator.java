package edu.platform.price;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PriceCalculator {

    public BigDecimal calculateDiscountedPrice(
            BigDecimal price,
            BigDecimal discountPercent) {

        if (price == null || discountPercent == null) {
            throw new IllegalArgumentException(
                    "Цена и скидка не должны быть null"
            );
        }

        if (price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Цена не может быть отрицательной"
            );
        }

        if (discountPercent.compareTo(BigDecimal.ZERO) < 0
                || discountPercent.compareTo(
                        new BigDecimal("100")) > 0) {

            throw new IllegalArgumentException(
                    "Скидка должна быть от 0 до 100 процентов"
            );
        }

        BigDecimal discount = discountPercent
                .divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);

        return price
                .multiply(BigDecimal.ONE.subtract(discount))
                .setScale(2, RoundingMode.HALF_UP);
    }
}