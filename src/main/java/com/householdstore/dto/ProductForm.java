package com.householdstore.dto;

import java.math.BigDecimal;

import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductForm {

    @NotBlank(message = "Mã sản phẩm không được để trống")
    @Size(max = 30, message = "Mã sản phẩm tối đa 30 ký tự")
    private String productCode;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự")
    private String name;

    @NotNull(message = "Vui lòng nhập giá bán")
    @DecimalMin(value = "1", message = "Giá bán phải lớn hơn 0")
    @Digits(integer = 12, fraction = 0,
            message = "Giá bán phải là số nguyên hợp lệ")
    private BigDecimal price;

    @NotBlank(message = "Vui lòng nhập nhóm sản phẩm")
    @Size(max = 100)
    private String category;

    @NotBlank(message = "Vui lòng nhập chất liệu")
    @Size(max = 100)
    private String material;

    @NotBlank(message = "Vui lòng nhập kích thước")
    @Size(max = 100)
    private String size;

    @NotBlank(message = "Vui lòng nhập thương hiệu")
    @Size(max = 100)
    private String brand;

    // File ảnh được tải lên từ biểu mẫu
    private MultipartFile imageFile;

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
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

    public MultipartFile getImageFile() {
        return imageFile;
    }

    public void setImageFile(MultipartFile imageFile) {
        this.imageFile = imageFile;
    }
}