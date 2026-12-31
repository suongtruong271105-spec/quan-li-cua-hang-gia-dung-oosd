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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.service.OrderService;
import com.householdstore.service.ProductService;

/**
 * Controller quản lý đơn hàng.
 * Thành viên 3 - UC14, UC19, UC20.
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
     * UC-14: Tiếp nhận yêu cầu thanh toán và tạo đơn hàng.
     */
    @PostMapping("/checkout")
    public String checkout(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            Order order = orderService.checkout(
                    authentication.getName());

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Thanh toán thành công! "
                    + "Đơn hàng đã được hoàn tất.");

            return "redirect:/orders/" + order.getId();

        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());

            return "redirect:/sales/cart";
        }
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

        model.addAttribute("orders", orders);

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

            // 3. Hiển thị phương thức thanh toán.
            String paymentMethodLabel = "Chưa xác định";

            if (order.getPaymentMethod() != null) {

                String paymentMethodName = order
                        .getPaymentMethod()
                        .getClass()
                        .getSimpleName();

                if ("Cash".equals(paymentMethodName)) {
                    paymentMethodLabel = "Tiền mặt";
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