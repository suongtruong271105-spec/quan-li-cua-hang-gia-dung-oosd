package com.householdstore.service;

import java.math.BigDecimal;

/**
 * DTO phục vụ hiển thị thông tin sản phẩm và tồn kho trên giao diện.
 */
public record InventoryItemView(
        String productCode,
        String productName,
        String category,
        String brand,
        String material,
        String size,
        BigDecimal sellingPrice,
        boolean active,
        int quantity,
        boolean lowStock) {
}