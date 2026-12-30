
package com.householdstore.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

import org.javamoney.moneta.Money;
import org.salespointframework.catalog.Product;

@Entity
public class HouseholdProduct extends Product {

    @Column(nullable = false, unique = true)
    private String productCode;

    private String material;

    private String size;

    private String brand;

    private boolean active = true;

    // Constructor dành cho JPA
    @SuppressWarnings("deprecation")
    protected HouseholdProduct() {
    }

    // Constructor tạo sản phẩm
    public HouseholdProduct(
            String productCode,
            String name,
            Money price,
            String material,
            String size,
            String brand) {

        super(name, price);

        this.productCode = productCode;
        this.material = material;
        this.size = size;
        this.brand = brand;
        this.active = true;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public boolean isActive() {
        return active;
    }

    // Ngừng kinh doanh sản phẩm
    public void discontinue() {
        this.active = false;
    }
}
