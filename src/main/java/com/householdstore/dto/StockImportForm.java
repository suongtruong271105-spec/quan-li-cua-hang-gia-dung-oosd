package com.householdstore.dto;

/**
 * Form dữ liệu cho biểu mẫu nhập thêm hàng (UC-10).
 * Giữ kiểu String cho số lượng và đơn giá để kiểm tra lỗi nhập liệu chi tiết
 * (rỗng, nhập chữ, nhập số thập phân) và giữ lại dữ liệu hợp lệ khi báo lỗi.
 */
public class StockImportForm {

    private String productCode = "";
    private String quantity = "";
    private String importPrice = "";

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getQuantity() {
        return quantity;
    }

    public void setQuantity(String quantity) {
        this.quantity = quantity;
    }

    public String getImportPrice() {
        return importPrice;
    }

    public void setImportPrice(String importPrice) {
        this.importPrice = importPrice;
    }
}