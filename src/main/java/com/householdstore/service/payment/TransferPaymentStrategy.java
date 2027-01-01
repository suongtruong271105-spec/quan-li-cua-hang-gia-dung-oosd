package com.householdstore.service.payment;

import javax.money.MonetaryAmount;

import org.salespointframework.payment.PaymentMethod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Chiến lược thanh toán chuyển khoản mô phỏng.
 *
 * Concrete Strategy trong Strategy Pattern.
 * Triển khai giao diện PaymentStrategy.
 */
@Component
public class TransferPaymentStrategy implements PaymentStrategy {

    private final boolean paymentSuccess;

    /**
     * Nhận cấu hình kết quả thanh toán từ application.properties.
     */
    public TransferPaymentStrategy(
            @Value("${app.payment.mock-success:true}")
            boolean paymentSuccess) {

        this.paymentSuccess = paymentSuccess;
    }

    /**
     * Mã định danh phương thức thanh toán.
     */
    @Override
    public String getCode() {
        return "TRANSFER";
    }

    /**
     * Phương thức chuyển khoản mô phỏng.
     */
    @Override
    public PaymentMethod getPaymentMethod() {
        return new TransferPaymentMethod();
    }

    /**
     * Thực hiện thanh toán chuyển khoản mô phỏng.
     */
    @Override
    public boolean pay(MonetaryAmount amount) {

        if (amount == null || amount.isNegativeOrZero()) {
            return false;
        }

        return paymentSuccess;
    }
}