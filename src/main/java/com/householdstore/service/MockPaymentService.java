package com.householdstore.service;

import javax.money.MonetaryAmount;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Thanh toán mô phỏng phục vụ UC-14.
 */
@Service
public class MockPaymentService {

    private final boolean paymentSuccess;

    public MockPaymentService(
            @Value("${app.payment.mock-success:true}")
            boolean paymentSuccess) {

        this.paymentSuccess = paymentSuccess;
    }

    /**
     * Mô phỏng kết quả thanh toán.
     *
     * @return true nếu thanh toán thành công.
     */
    public boolean processPayment(MonetaryAmount amount) {

        if (amount == null || amount.isNegativeOrZero()) {
            return false;
        }

        return paymentSuccess;
    }
}