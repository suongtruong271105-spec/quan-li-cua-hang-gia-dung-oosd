package com.householdstore.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;

import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Xử lý nghiệp vụ tra cứu lịch sử đơn hàng
 * và xem chi tiết đơn hàng.
 *
 * Thành viên 3 - UC19 và UC20.
 */
@Service
public class OrderService {

    private static final Role MANAGER_ROLE =
            Role.of("MANAGER");

    private final OrderManagement<Order> orderManagement;

    private final UserAccountManagement userAccountManagement;

    public OrderService(
            OrderManagement<Order> orderManagement,
            UserAccountManagement userAccountManagement) {

        this.orderManagement = orderManagement;
        this.userAccountManagement = userAccountManagement;
    }

    /**
     * UC-19: Tra cứu lịch sử đơn hàng.
     *
     * Quản lý được xem toàn bộ đơn hàng.
     * Nhân viên chỉ xem các đơn hàng do mình thực hiện.
     *
     * Bao gồm cả đơn hàng COMPLETED và CANCELED.
     */
    @Transactional(readOnly = true)
    public List<Order> getOrderHistory(String username) {

        UserAccount user = findUser(username);

        List<Order> orders = new ArrayList<>();

        // Quản lý được xem tất cả đơn hàng.
        if (user.hasRole(MANAGER_ROLE)) {

            orders.addAll(
                    orderManagement.findAll(Pageable.unpaged())
                            .getContent());

        } else {

            // Nhân viên chỉ xem đơn hàng của chính mình.
            orders.addAll(
                    orderManagement.findBy(user).toList());
        }

        // Đơn hàng mới nhất hiển thị trước.
        return orders.stream()
                .sorted(
                        Comparator.comparing(
                                Order::getDateCreated
                        ).reversed()
                )
                .toList();
    }

    /**
     * UC-20: Xem chi tiết đơn hàng.
     *
     * Quản lý được xem mọi đơn hàng.
     * Nhân viên chỉ được xem đơn hàng do mình thực hiện.
     */
    @Transactional(readOnly = true)
    public Order getOrderDetail(
            Order.OrderIdentifier orderId,
            String username) {

        UserAccount user = findUser(username);

        // Tìm đơn hàng theo mã.
        Order order = orderManagement.get(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy đơn hàng."));

        boolean isManager = user.hasRole(MANAGER_ROLE);

        // Kiểm tra người thực hiện đơn hàng.
        boolean isOwner = Objects.equals(
                order.getUserAccountIdentifier(),
                user.getId());

        // Nhân viên không được xem đơn hàng của người khác.
        if (!isManager && !isOwner) {

            throw new AccessDeniedException(
                    "Bạn không có quyền xem đơn hàng này.");
        }

        return order;
    }

    /**
     * Tìm tài khoản theo username đang đăng nhập.
     */
    private UserAccount findUser(String username) {

        if (username == null || username.isBlank()) {

            throw new AccessDeniedException(
                    "Phiên đăng nhập không hợp lệ.");
        }

        return userAccountManagement
                .findByUsername(username)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Không tìm thấy tài khoản đăng nhập."));
    }
}