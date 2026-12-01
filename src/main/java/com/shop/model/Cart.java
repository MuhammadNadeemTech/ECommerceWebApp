package com.shop.model;

import java.math.BigDecimal;
import java.util.List;

public record Cart(List<CartItem> items, int itemCount, BigDecimal subtotal,
                   BigDecimal shippingFee, BigDecimal total) {
}
