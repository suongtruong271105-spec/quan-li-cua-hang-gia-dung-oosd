
package com.householdstore.domain;

import org.javamoney.moneta.Money;
import org.salespointframework.catalog.Product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class HouseholdProduct extends Product {

    @Column(nullable = false, unique = true)
    private String productCode;

    private String material;

    private String size;

    private String brand;
    @Column(length = 255)
    private String image;
    private boolean active = true;

    @SuppressWarnings("deprecation")
    protected HouseholdProduct() {
    }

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
    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }
    public boolean isActive() {
        return active;
    }

    public void discontinue() {
        this.active = false;
    }
}
