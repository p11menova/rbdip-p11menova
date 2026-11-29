package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingDiscountCompositionTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @Test
    void appliesBulkDiscountOnlyToEligibleLinesBeforeVipAndFixedCoupon() {
        var bulk = new PricingCalculator.LineItem(new BigDecimal("20.00"), 11);
        var single = new PricingCalculator.LineItem(new BigDecimal("33.33"), 1);

        assertThat(calculator.calculateOrderTotal(List.of(bulk, single), "vip", "SAVE10"))
                .isEqualTo(new BigDecimal("208.10"));
    }

    @Test
    void checksLargeOrderThresholdAfterThePercentageCoupon() {
        var item = new PricingCalculator.LineItem(new BigDecimal("1250.01"), 1);

        assertThat(calculator.calculateOrderTotal(List.of(item), "regular", "SAVE20PERCENT"))
                .isEqualTo(new BigDecimal("980.01"));
    }

    @Test
    void roundsTheSumInsteadOfRoundingEachLine() {
        var item = new PricingCalculator.LineItem(new BigDecimal("0.005"), 1);

        assertThat(calculator.calculateOrderTotal(List.of(item, item), null, null))
                .isEqualTo(new BigDecimal("0.01"));
    }
}
