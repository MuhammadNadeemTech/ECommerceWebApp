package com.shop.model;

import java.time.LocalDateTime;

/** One step in order tracking, e.g. SHIPPED at 2025-06-11 10:00 */
public record StatusHistory(String status, String note, LocalDateTime changedAt) {
}
