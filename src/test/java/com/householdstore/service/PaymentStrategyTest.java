
package com.householdstore.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.javamoney.moneta.Money;
import org.junit.jupiter.api.Test;
import org.salespointframework.payment.Cash;

import com.householdstore.service.payment.CashPaymentStrategy;
import com.householdstore.service.payment.PaymentStrategy;
import com.householdstore.service.payment.TransferPaymentMethod;
import com.householdstore.service.payment.TransferPaymentStrategy;

/**
 * Kiểm thử các chiến lược thanh toán.
 *
 * Thành viên 3 - UC16.
 */
class PaymentStrategyTest {

    /**
     * TC01: Kiểm thử thanh toán tiền mặt.
     */
    @Test
    void cashStrategy_shouldHandlePaymentCorrectly() {

        PaymentStrategy successStrategy =
                new CashPaymentStrategy(true);

        PaymentStrategy failureStrategy =
                new CashPaymentStrategy(false);

        // Kiểm tra mã phương thức thanh toán.
        assertThat(successStrategy.getCode())
                .isEqualTo("CASH");

        // Kiểm tra phương thức thanh toán Salespoint.
        assertThat(successStrategy.getPaymentMethod())
                .isEqualTo(Cash.CASH);

        // Thanh toán hợp lệ và được cấu hình thành công.
        assertThat(successStrategy.pay(
                Money.of(125_000, "VND")))
                .isTrue();

        // Thanh toán được cấu hình thất bại.
        assertThat(failureStrategy.pay(
                Money.of(125_000, "VND")))
                .isFalse();

        // Không chấp nhận số tiền không hợp lệ.
        assertThat(successStrategy.pay(null))
                .isFalse();

        assertThat(successStrategy.pay(
                Money.of(0, "VND")))
                .isFalse();

        assertThat(successStrategy.pay(
                Money.of(-1, "VND")))
                .isFalse();
    }

    /**
     * TC02: Kiểm thử thanh toán chuyển khoản.
     */
    @Test
    void transferStrategy_shouldHandlePaymentCorrectly() {

        PaymentStrategy successStrategy =
                new TransferPaymentStrategy(true);

        PaymentStrategy failureStrategy =
                new TransferPaymentStrategy(false);

        // Kiểm tra mã phương thức thanh toán.
        assertThat(successStrategy.getCode())
                .isEqualTo("TRANSFER");

        // Kiểm tra đối tượng phương thức chuyển khoản.
        assertThat(successStrategy.getPaymentMethod())
                .isInstanceOf(TransferPaymentMethod.class);

        // Thanh toán hợp lệ và được cấu hình thành công.
        assertThat(successStrategy.pay(
                Money.of(250_000, "VND")))
                .isTrue();

        // Thanh toán được cấu hình thất bại.
        assertThat(failureStrategy.pay(
                Money.of(250_000, "VND")))
                .isFalse();

        // Không chấp nhận số tiền không hợp lệ.
        assertThat(successStrategy.pay(null))
                .isFalse();

        assertThat(successStrategy.pay(
                Money.of(0, "VND")))
                .isFalse();

        assertThat(successStrategy.pay(
                Money.of(-1, "VND")))
                .isFalse();
    }
}
