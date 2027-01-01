package com.householdstore.service.payment;

import org.salespointframework.payment.PaymentMethod;

/**
 * Phương thức chuyển khoản mô phỏng.
 *
 * Dùng để phân biệt đơn hàng thanh toán
 * bằng chuyển khoản với đơn tiền mặt.
 */
public final class TransferPaymentMethod extends PaymentMethod {

    private static final long serialVersionUID = 1L;

    public TransferPaymentMethod() {
        super("Chuyển khoản mô phỏng");
    }
}