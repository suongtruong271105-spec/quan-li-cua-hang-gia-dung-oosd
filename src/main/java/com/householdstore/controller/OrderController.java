package com.householdstore.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderLine;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.service.OrderService;
import com.householdstore.service.ProductService;

/**
 * Controller quản lý đơn hàng. UC19, UC20.
 */
@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final ProductService productService;

    public OrderController(
            OrderService orderService,
            ProductService productService) {

        this.orderService = orderService;
        this.productService = productService;
    }

    /**
     * UC-19: Hiển thị lịch sử đơn hàng.
     */
    @GetMapping
    public String showOrderHistory(
            Authentication authentication,
            Model model) {

        List<Order> orders =
                orderService.getOrderHistory(
                        authentication.getName());

        // Chuyển phương thức thanh toán thành tên dễ hiểu.
        Map<String, String> paymentMethodLabels = new HashMap<>();

        for (Order order : orders) {

            String label = "Chưa xác định";

            if (order.getPaymentMethod() != null) {

                String paymentMethodName = order
                        .getPaymentMethod()
                        .getClass()
                        .getSimpleName();

                if ("Cash".equals(paymentMethodName)) {

                    label = "Tiền mặt";

                } else if ("TransferPaymentMethod"
                        .equals(paymentMethodName)) {

                    label = "Chuyển khoản mô phỏng";

                } else {

                    label = paymentMethodName;
                }
            }

            paymentMethodLabels.put(
                    order.getId().toString(),
                    label);
        }

        model.addAttribute("orders", orders);

        model.addAttribute("orders", orders);
        model.addAttribute("paymentMethodLabels", paymentMethodLabels);

        return "orders/list";
    }

    /**
     * UC-20: Xem chi tiết đơn hàng.
     */
    @GetMapping("/{id}")
    public String showOrderDetail(
            @PathVariable("id")
            Order.OrderIdentifier orderId,

            Authentication authentication,
            Model model) {

        try {

            // 1. Lấy đơn hàng và kiểm tra quyền truy cập.
            Order order = orderService.getOrderDetail(
                    orderId,
                    authentication.getName());

            model.addAttribute("order", order);

            // 2. Tra cứu mã sản phẩm từ HouseholdCatalog.
            // Dùng String làm khóa để Thymeleaf tra cứu thống nhất.
            Map<String, String> productCodes = new HashMap<>();

            for (OrderLine line : order.getOrderLines()) {

                ProductIdentifier productId =
                        line.getProductIdentifier();

                String productCode = productService
                        .findById(productId)
                        .map(HouseholdProduct::getProductCode)
                        .orElse("Không còn trong danh mục");

                productCodes.put(
                        productId.toString(),
                        productCode);
            }

            model.addAttribute(
                    "productCodes",
                    productCodes);

            // 3. Hiển thị tên phương thức thanh toán.
            String paymentMethodLabel = "Chưa xác định";

            if (order.getPaymentMethod() != null) {

                String paymentMethodName = order
                        .getPaymentMethod()
                        .getClass()
                        .getSimpleName();

                if ("Cash".equals(paymentMethodName)) {

                    paymentMethodLabel = "Tiền mặt";

                } else if ("TransferPaymentMethod".equals(paymentMethodName)) {

                    paymentMethodLabel = "Chuyển khoản mô phỏng";

                } else {

                    paymentMethodLabel =
                            order.getPaymentMethod().toString();
                }
            }

            model.addAttribute(
                    "paymentMethodLabel",
                    paymentMethodLabel);

            return "orders/detail";

        } catch (IllegalArgumentException ex) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    ex.getMessage(),
                    ex);
        }
    }
}