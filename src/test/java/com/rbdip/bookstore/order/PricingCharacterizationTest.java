package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PricingCharacterizationTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @ParameterizedTest
    @CsvSource({
        "10, 10, regular, , 100.00",
        "10, 11, regular, , 104.50",
        "100, 1, vip, , 90.00",
        "100, 1, wholesale, , 85.00",
        "100, 1, vip, SAVE10, 80.00",
        "100, 1, wholesale, SAVE20PERCENT, 68.00",
        "100, 1, VIP, UNKNOWN, 100.00",
        "9, 1, , SAVE10, 0.00",
        "10, 1, , SAVE10, 0.00",
        "1, -1, , , 0.00",
        "-1, 1, , , 0.00",
        "1.005, 1, , , 1.01",
        "1000, 1, , , 1000.00",
        "1000.01, 1, , , 980.01",
        "1010, 1, , SAVE10, 1000.00"
    })
    void calculatesTotal(String price, int quantity, String customerType, String coupon, String expected) {
        var item = new PricingCalculator.LineItem(new BigDecimal(price), quantity);
        assertThat(calculator.calculateOrderTotal(List.of(item), customerType, coupon))
                .isEqualTo(new BigDecimal(expected));
    }

    @Test
    void emptyOrderHasZeroTotal() {
        assertThat(calculator.calculateOrderTotal(List.of(), null, "SAVE10"))
                .isEqualTo(new BigDecimal("0.00"));
    }
}
