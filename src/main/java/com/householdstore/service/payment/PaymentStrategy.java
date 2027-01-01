package com.householdstore.service.payment;

import javax.money.MonetaryAmount;

import org.salespointframework.payment.PaymentMethod;

/**
 * Interface chung cho các chiến lược thanh toán mô phỏng.
 */
public interface PaymentStrategy {

    String getCode();

    PaymentMethod getPaymentMethod();

    boolean pay(MonetaryAmount amount);
}