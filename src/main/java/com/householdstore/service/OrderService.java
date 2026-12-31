
package com.householdstore.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.javamoney.moneta.Money;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.payment.Cash;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;

import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Xử lý nghiệp vụ tạo đơn hàng, thanh toán
 * và tra cứu lịch sử đơn hàng.
 *
 * Thành viên 3 - UC12 đến UC20.
 */
@Service
public class OrderService {

    private static final Role MANAGER_ROLE =
            Role.of("MANAGER");

    private final Cart cart;
    private final SalesService salesService;
    private final MockPaymentService mockPaymentService;
    private final OrderManagement<Order> orderManagement;
    private final UserAccountManagement userAccountManagement;

    public OrderService(
            Cart cart,
            SalesService salesService,
            MockPaymentService mockPaymentService,
            OrderManagement<Order> orderManagement,
            UserAccountManagement userAccountManagement) {

        this.cart = cart;
        this.salesService = salesService;
        this.mockPaymentService = mockPaymentService;
        this.orderManagement = orderManagement;
        this.userAccountManagement = userAccountManagement;
    }

    /**
     * UC-14: Xác nhận bán hàng và hoàn tất đơn.
     *
     * Giỏ hàng đã lưu trong H2 chỉ được xóa
     * khi transaction thanh toán commit thành công.
     */
    @Transactional(rollbackFor = Exception.class)
    public Order checkout(String username) {

        // 1. Khôi phục giỏ hàng của tài khoản hiện tại.
        salesService.loadCartForUser(username);

        // 2. Kiểm tra giỏ hàng.
        if (cart.isEmpty()) {
            throw new IllegalStateException(
                    "Giỏ hàng đang trống.");
        }

        // 3. Kiểm tra lại sản phẩm, giá và tồn kho.
        salesService.validateCart(username);

        // 4. Xác định nhân viên thực hiện giao dịch.
        UserAccount cashier = findUser(username);

        // 5. Thanh toán mô phỏng.
        if (!mockPaymentService.processPayment(cart.getPrice())) {

            throw new IllegalStateException(
                    "Thanh toán thất bại. "
                    + "Vui lòng thử lại. "
                    + "Giỏ hàng và tồn kho được giữ nguyên.");
        }

        // 6. Tạo đơn hàng từ Cart của Salespoint.
        Order order = cart.createOrderFor(cashier.getId());

        // 7. Thêm dòng điều chỉnh tiền tệ 0 VND.
        // Salespoint 11.0.0 mặc định dùng EUR nếu danh sách
        // ChargeLine rỗng. Dòng 0 VND giúp tổng tiền thống nhất VND.
        order.addChargeLine(
                Money.of(0, "VND"),
                "Currency alignment (0 VND)"
        );

        // 8. Chọn phương thức thanh toán tiền mặt.
        order.setPaymentMethod(Cash.CASH);

        // 9. Lưu đơn hàng bằng Salespoint.
        order = orderManagement.save(order);

        // 10. Xác nhận thanh toán bằng Salespoint.
        boolean paid = orderManagement.payOrder(order);

        if (!paid) {
            throw new IllegalStateException(
                    "Salespoint không thể xác nhận thanh toán.");
        }

        // 11. Hoàn tất đơn hàng.
        // Salespoint thực hiện cập nhật tồn kho
        // theo cơ chế Inventory của framework.
        orderManagement.completeOrder(order);

        // 12. Xóa dữ liệu giỏ hàng đã lưu trong H2.
        // Phương thức này tham gia transaction checkout hiện tại.
        // Nếu checkout rollback, thao tác xóa cũng rollback.
        salesService.deletePersistedCart(username);

        // 13. Chỉ xóa Cart trong Session sau khi transaction commit.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        cart.clear();
                    }
                });

        return order;
    }

    /**
     * UC-19: Tra cứu lịch sử đơn hàng.
     *
     * Manager xem toàn bộ đơn.
     * Staff chỉ xem đơn do mình thực hiện.
     */
    @Transactional(readOnly = true)
    public List<Order> getOrderHistory(String username) {

        UserAccount user = findUser(username);

        List<Order> orders = new ArrayList<>();

        if (user.hasRole(MANAGER_ROLE)) {

            orders.addAll(
                    orderManagement.findAll(Pageable.unpaged())
                            .getContent());

        } else {

            orders.addAll(
                    orderManagement.findBy(user).toList());
        }

        // Sắp xếp đơn mới nhất lên trước.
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
     * Manager được xem mọi đơn.
     * Staff chỉ được xem đơn của mình.
     */
    @Transactional(readOnly = true)
    public Order getOrderDetail(
            Order.OrderIdentifier orderId,
            String username) {

        UserAccount user = findUser(username);

        Order order = orderManagement.get(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy đơn hàng."));

        boolean isManager = user.hasRole(MANAGER_ROLE);

        boolean isOwner = Objects.equals(
                order.getUserAccountIdentifier(),
                user.getId());

        if (!isManager && !isOwner) {
            throw new AccessDeniedException(
                    "Bạn không có quyền xem đơn hàng này.");
        }

        return order;
    }

    /**
     * Tìm tài khoản nhân viên hoặc quản lý
     * theo username đang đăng nhập.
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
