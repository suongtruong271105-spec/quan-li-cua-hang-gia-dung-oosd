
package com.householdstore.service;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.util.Streamable;

/**
 * Kiểm thử nghiệp vụ tra cứu lịch sử đơn hàng.
 *
 * Thành viên 3 - UC19.
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderManagement<Order> orderManagement;

    @Mock
    private UserAccountManagement userAccountManagement;

    @Mock
    private UserAccount staff;

    @Mock
    private UserAccount manager;

    @Mock
    private Order order;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderManagement,
                userAccountManagement);
    }

    /**
     * TC01: Nhân viên chỉ xem được lịch sử đơn hàng của mình.
     */
    @Test
    void getOrderHistory_shouldReturnStaffOwnOrders() {

        when(userAccountManagement.findByUsername("staff"))
                .thenReturn(Optional.of(staff));

        when(staff.hasRole(any(Role.class)))
                .thenReturn(false);

        when(orderManagement.findBy(staff))
                .thenReturn(Streamable.of(order));

        List<Order> result =
                orderService.getOrderHistory("staff");

        assertThat(result)
                .containsExactly(order);

        // Nhân viên chỉ truy vấn đơn hàng của chính mình.
        verify(orderManagement).findBy(staff);

        // Không được truy vấn toàn bộ đơn hàng.
        verify(orderManagement, never())
                .findAll(any(Pageable.class));
    }

    /**
     * TC02: Quản lý xem được toàn bộ lịch sử đơn hàng.
     */
    @Test
    void getOrderHistory_shouldReturnAllOrdersForManager() {

        when(userAccountManagement.findByUsername("manager"))
                .thenReturn(Optional.of(manager));

        when(manager.hasRole(any(Role.class)))
                .thenReturn(true);

        when(orderManagement.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(order)));

        List<Order> result =
                orderService.getOrderHistory("manager");

        assertThat(result)
                .containsExactly(order);

        // Quản lý được truy vấn toàn bộ đơn hàng.
        verify(orderManagement)
                .findAll(any(Pageable.class));

        // Không giới hạn truy vấn theo tài khoản quản lý.
        verify(orderManagement, never())
                .findBy(manager);
    }
}
