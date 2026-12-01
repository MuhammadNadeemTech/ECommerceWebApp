package com.shop;

import static org.junit.jupiter.api.Assertions.*;

import com.shop.util.Pricing;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PricingTest {

    @Test
    void smallOrderPaysShipping() {
        assertEquals(new BigDecimal("250"), Pricing.shippingFor(new BigDecimal("4999")));
    }

    @Test
    void orderOf5000OrMoreHasFreeShipping() {
        assertEquals(BigDecimal.ZERO, Pricing.shippingFor(new BigDecimal("5000")));
        assertEquals(BigDecimal.ZERO, Pricing.shippingFor(new BigDecimal("12000")));
    }

    @Test
    void emptyCartHasNoShipping() {
        assertEquals(BigDecimal.ZERO, Pricing.shippingFor(BigDecimal.ZERO));
    }
}
