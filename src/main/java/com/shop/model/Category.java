package com.shop.model;

/** productCount = how many active products are in this category */
public record Category(int id, String name, String description, int productCount) {
}
