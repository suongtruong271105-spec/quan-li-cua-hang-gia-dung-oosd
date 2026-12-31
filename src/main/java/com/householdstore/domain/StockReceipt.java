package com.householdstore.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.salespointframework.useraccount.UserAccount;

/**
 * Thực thể phiếu nhập hàng, lưu lịch sử từng lần nhập kho theo sản phẩm.
 * Đơn giá nhập được lưu cố định theo từng phiếu, không ghi đè các lần nhập trước
 * và không làm thay đổi giá bán hiện tại của sản phẩm (BR-24, BR-25, BR-27).
 */
@Entity
@Table(name = "stock_receipts")
public class StockReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String receiptCode;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private HouseholdProduct product;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 19, scale = 0)
    private BigDecimal importPrice;

    @Column(nullable = false, precision = 19, scale = 0)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private LocalDateTime importDate;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "performed_by_id", nullable = false)
    private UserAccount performedBy;

    protected StockReceipt() {
        // Constructor dành cho JPA
    }

    public StockReceipt(
            String receiptCode,
            HouseholdProduct product,
            int quantity,
            BigDecimal importPrice,
            LocalDateTime importDate,
            UserAccount performedBy) {

        if (receiptCode == null || receiptCode.isBlank()) {
            throw new IllegalArgumentException("Mã phiếu nhập không được để trống.");
        }
        Objects.requireNonNull(product, "Sản phẩm không được để trống.");
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng nhập phải là số nguyên dương.");
        }
        if (importPrice == null || importPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Đơn giá nhập phải lớn hơn 0.");
        }
        Objects.requireNonNull(importDate, "Thời gian nhập không được để trống.");
        Objects.requireNonNull(performedBy, "Người thực hiện không được để trống.");

        this.receiptCode = receiptCode;
        this.product = product;
        this.quantity = quantity;
        this.importPrice = importPrice;
        // BR-24: Thành tiền nhập được tính trực tiếp từ số lượng nhập và đơn giá nhập
        this.totalAmount = importPrice.multiply(BigDecimal.valueOf(quantity));
        this.importDate = importDate;
        this.performedBy = performedBy;
    }

    public Long getId() {
        return id;
    }

    public String getReceiptCode() {
        return receiptCode;
    }

    public HouseholdProduct getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getImportPrice() {
        return importPrice;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public LocalDateTime getImportDate() {
        return importDate;
    }

    public UserAccount getPerformedBy() {
        return performedBy;
    }
}