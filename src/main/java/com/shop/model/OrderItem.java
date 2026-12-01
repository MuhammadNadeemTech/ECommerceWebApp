package com.shop.model;

import java.math.BigDecimal;

public record OrderItem(int productId, String productName, BigDecimal unitPrice, int quantity,
                        BigDecimal lineTotal, String imageUrl) {
}
