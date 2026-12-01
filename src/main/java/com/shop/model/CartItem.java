package com.shop.model;

import java.math.BigDecimal;

/** One line in the cart, joined with the product's current price and stock */
public record CartItem(int productId, String name, BigDecimal price, String imageUrl,
                       int quantity, int stock, boolean available, BigDecimal lineTotal) {
}
