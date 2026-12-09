
package edu.platform.demo;

import edu.platform.price.PriceCalculator;
import java.math.BigDecimal;

public class Main {

    public static void main(String[] args) {
        PriceCalculator calculator = new PriceCalculator();

        BigDecimal price = new BigDecimal("5000");
        BigDecimal discount = new BigDecimal("10");

        BigDecimal result =
                calculator.calculateDiscountedPrice(price, discount);

        System.out.println("Исходная цена: " + price);
        System.out.println("Скидка: " + discount + "%");
        System.out.println("Цена со скидкой: " + result);
    }
}