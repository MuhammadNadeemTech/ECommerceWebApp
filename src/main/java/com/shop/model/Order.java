package com.shop.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * An order. In lists, items and history are empty (only itemCount is filled);
 * on the detail page they are filled too.
 */
public record Order(int id, int userId, String customerName, String customerEmail, String status,
                    BigDecimal subtotal, BigDecimal shippingFee, BigDecimal totalAmount,
                    String paymentMethod, String shippingName, String shippingPhone,
                    String shippingAddress, String city, LocalDateTime orderDate, int itemCount,
                    List<OrderItem> items, List<StatusHistory> history) {
}
