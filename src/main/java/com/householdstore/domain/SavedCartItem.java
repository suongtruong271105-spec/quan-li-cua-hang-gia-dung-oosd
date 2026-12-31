package com.householdstore.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Lưu một sản phẩm trong giỏ hàng của một tài khoản.
 * Đây là dữ liệu bổ sung để khôi phục Cart của Salespoint.
 */
@Entity
@Table(
    name = "SAVED_CART_ITEMS",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "UK_SAVED_CART_OWNER_PRODUCT",
            columnNames = {
                "OWNER_USERNAME",
                "PRODUCT_IDENTIFIER"
            }
        )
    }
)
public class SavedCartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "OWNER_USERNAME",
        nullable = false,
        length = 100
    )
    private String ownerUsername;

    @Column(
        name = "PRODUCT_IDENTIFIER",
        nullable = false,
        length = 100
    )
    private String productIdentifier;

    @Column(name = "QUANTITY", nullable = false)
    private int quantity;

    @Column(
        name = "UNIT_PRICE",
        nullable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal unitPrice;

    @Column(
        name = "CURRENCY_CODE",
        nullable = false,
        length = 3
    )
    private String currencyCode;

    protected SavedCartItem() {
    }

    public SavedCartItem(
            String ownerUsername,
            String productIdentifier,
            int quantity,
            BigDecimal unitPrice,
            String currencyCode) {

        this.ownerUsername = ownerUsername;
        this.productIdentifier = productIdentifier;

        updateSnapshot(
                quantity,
                unitPrice,
                currencyCode
        );
    }

    public void updateSnapshot(
            int quantity,
            BigDecimal unitPrice,
            String currencyCode) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Số lượng sản phẩm phải lớn hơn 0.");
        }

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Đơn giá sản phẩm không hợp lệ.");
        }

        if (currencyCode == null || currencyCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Mã tiền tệ không hợp lệ.");
        }

        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.currencyCode = currencyCode;
    }

    public Long getId() {
        return id;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public String getProductIdentifier() {
        return productIdentifier;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }
}