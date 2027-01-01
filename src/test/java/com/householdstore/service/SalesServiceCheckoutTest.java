
package com.householdstore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.javamoney.moneta.Money;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.salespointframework.order.Cart;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.payment.Cash;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.salespointframework.useraccount.UserAccountManagement;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.householdstore.config.CartSessionState;
import com.householdstore.service.payment.PaymentStrategy;

/**
 * Kiểm thử nghiệp vụ thanh toán và checkout.
 *
 * Thành viên 3 - UC14, UC16, UC17, UC18.
 */
@ExtendWith(MockitoExtension.class)
class SalesServiceCheckoutTest {

    private static final String USERNAME = "staff";

    @Mock
    private Cart cart;

    @Mock
    private ProductService productService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PersistentCartService persistentCartService;

    @Mock
    private CartSessionState cartSessionState;

    @Mock
    private OrderManagement<Order> orderManagement;

    @Mock
    private UserAccountManagement userAccountManagement;

    @Mock
    private UserAccount userAccount;

    @Mock
    private UserAccountIdentifier userAccountIdentifier;

    @Mock
    private Order order;

    @Mock
    private PaymentStrategy paymentStrategy;

    private SalesService salesService;

    @BeforeEach
    void setUp() {

        salesService = new SalesService(
                cart,
                productService,
                inventoryService,
                persistentCartService,
                cartSessionState,
                orderManagement,
                userAccountManagement,
                List.of(paymentStrategy));
    }

    @AfterEach
    void cleanUp() {

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    /**
     * Chuẩn bị giỏ hàng và thông tin người thanh toán hợp lệ.
     */
    private void prepareValidCheckout() {

        // Cart hiện thuộc tài khoản nhân viên.
        when(cartSessionState.getOwnerUsername())
                .thenReturn(USERNAME);

        // Giả lập giỏ có dữ liệu.
        when(cart.isEmpty())
                .thenReturn(false);

        // Không có sản phẩm lỗi cần kiểm tra trong test này.
        when(cart.iterator())
                .thenReturn(Collections.emptyIterator());

        // Tìm tài khoản nhân viên.
        when(userAccountManagement.findByUsername(USERNAME))
                .thenReturn(Optional.of(userAccount));

        when(userAccount.getId())
                .thenReturn(userAccountIdentifier);

        // Tạo đơn hàng từ giỏ.
        when(cart.createOrderFor(userAccountIdentifier))
                .thenReturn(order);

        // Chọn chiến lược tiền mặt.
        when(paymentStrategy.getCode())
                .thenReturn("CASH");

        when(paymentStrategy.getPaymentMethod())
                .thenReturn(Cash.CASH);

        // Lưu đơn hàng.
        when(orderManagement.save(order))
                .thenReturn(order);

        // Tổng tiền đơn hàng.
        when(order.getTotal())
                .thenReturn(Money.of(125_000, "VND"));
    }

    /**
     * TC01: Thanh toán thành công.
     *
     * Mong đợi:
     * - Đơn hàng được lưu.
     * - Đơn hàng được thanh toán và hoàn tất.
     * - Giỏ hàng lưu trong H2 được xóa.
     * - Giỏ Session chỉ được xóa sau commit.
     */
    @Test
    void checkout_shouldCompleteOrderAndClearCartAfterCommit() {

        prepareValidCheckout();

        when(paymentStrategy.pay(
                org.mockito.ArgumentMatchers.any()))
                .thenReturn(true);

        when(orderManagement.payOrder(order))
                .thenReturn(true);

        // Mô phỏng transaction đang hoạt động.
        TransactionSynchronizationManager.initSynchronization();

        try {

            Order result = salesService.checkout(
                    USERNAME,
                    "CASH");

            assertThat(result).isSameAs(order);

            verify(orderManagement).save(order);

            verify(orderManagement).payOrder(order);

            verify(orderManagement).completeOrder(order);

            verify(persistentCartService)
                    .deleteCart(USERNAME);

            // Giỏ Session chưa bị xóa trước commit.
            verify(cart, never()).clear();

            // Mô phỏng callback sau khi transaction commit.
            for (TransactionSynchronization synchronization :
                    TransactionSynchronizationManager.getSynchronizations()) {

                synchronization.afterCommit();
            }

            // Giỏ Session được xóa sau commit.
            verify(cart).clear();

        } finally {

            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    /**
     * TC02: Thanh toán thất bại.
     *
     * Mong đợi:
     * - Đơn hàng được lưu.
     * - Đơn hàng bị hủy.
     * - Không hoàn tất đơn hàng.
     * - Không xóa giỏ hàng.
     */
    @Test
    void checkout_shouldCancelOrderAndKeepCartWhenPaymentFails() {

        prepareValidCheckout();

        when(paymentStrategy.pay(
                org.mockito.ArgumentMatchers.any()))
                .thenReturn(false);

        when(orderManagement.cancelOrder(
                eq(order),
                anyString()))
                .thenReturn(true);

        Order result = salesService.checkout(
                USERNAME,
                "CASH");

        assertThat(result).isSameAs(order);

        verify(orderManagement).save(order);

        verify(orderManagement).cancelOrder(
                eq(order),
                anyString());

        // Không xác nhận thanh toán.
        verify(orderManagement, never())
                .payOrder(order);

        // Không hoàn tất đơn hàng.
        verify(orderManagement, never())
                .completeOrder(order);

        // Giữ nguyên giỏ trong H2.
        verify(persistentCartService, never())
                .deleteCart(USERNAME);

        // Giữ nguyên giỏ trong Session.
        verify(cart, never()).clear();
    }

    /**
     * TC03: Từ chối thanh toán khi giỏ hàng trống.
     *
     * Mong đợi:
     * - Hiển thị lỗi giỏ hàng trống.
     * - Không tìm tài khoản thanh toán.
     * - Không tạo đơn hàng.
     */
    @Test
    void checkout_shouldRejectEmptyCart() {

        when(cartSessionState.getOwnerUsername())
                .thenReturn(USERNAME);

        when(cart.isEmpty())
                .thenReturn(true);

        assertThatThrownBy(() ->
                salesService.checkout(USERNAME, "CASH"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("đang trống");

        verify(orderManagement, never())
                .save(order);

        verify(userAccountManagement, never())
                .findByUsername(USERNAME);

        verify(paymentStrategy, never())
                .pay(org.mockito.ArgumentMatchers.any());
    }
}
