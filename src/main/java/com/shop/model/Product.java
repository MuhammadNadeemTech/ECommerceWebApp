package com.shop.model;

import java.math.BigDecimal;

public record Product(int id, int categoryId, String categoryName, String name, String description,
                      BigDecimal price, int stock, String imageUrl, boolean active) {
}
