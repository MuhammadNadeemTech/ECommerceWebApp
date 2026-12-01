package com.shop.util;

import java.math.BigDecimal;

/**
 * Shipping rule: FREE shipping on orders of Rs 5,000 or more, otherwise Rs 250.
 * Kept in one place so the cart page and checkout always agree.
 */
public final class Pricing {

    public static final BigDecimal FREE_SHIPPING_FROM = new BigDecimal("5000");
    public static final BigDecimal SHIPPING_FEE = new BigDecimal("250");

    private Pricing() {
    }

    public static BigDecimal shippingFor(BigDecimal subtotal) {
        if (subtotal.signum() == 0 || subtotal.compareTo(FREE_SHIPPING_FROM) >= 0) {
            return BigDecimal.ZERO;
        }
        return SHIPPING_FEE;
    }
}
