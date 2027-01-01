
package com.householdstore.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Order;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.service.InventoryService;
import com.householdstore.service.ProductService;
import com.householdstore.service.SalesService;

/**
 * Controller xử lý giao diện bán hàng và giỏ hàng.
 *
 * Thành viên 3 - UC12 đến UC18.
 *
 * Tiếp nhận yêu cầu từ giao diện và chuyển nghiệp vụ
 * sang SalesService và InventoryService.
 */
@Controller
@RequestMapping("/sales")
public class SalesController {

    private final ProductService productService;
    private final SalesService salesService;
    private final InventoryService inventoryService;

    public SalesController(
            ProductService productService,
            SalesService salesService,
            InventoryService inventoryService) {

        this.productService = productService;
        this.salesService = salesService;
        this.inventoryService = inventoryService;
    }

    /**
     * UC-12: Hiển thị danh sách sản phẩm phục vụ bán hàng.
     *
     * Bao gồm:
     * - Tìm kiếm sản phẩm theo tên hoặc mã.
     * - Hiển thị tình trạng tồn kho.
     * - Cung cấp số lượng tồn kho cho giao diện.
     */
    @GetMapping
    public String showSalesPage(
            @RequestParam(defaultValue = "") String keyword,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        // Khôi phục giỏ hàng của tài khoản hiện tại.
        salesService.loadCartForUser(username);

        // Chuẩn hóa từ khóa tìm kiếm.
        String normalizedKeyword = keyword.trim()
                .toLowerCase(Locale.ROOT);

        // Lấy sản phẩm đang kinh doanh và lọc theo từ khóa.
        List<HouseholdProduct> products =
                productService.findActiveProducts()
                        .stream()
                        .filter(product ->
                                normalizedKeyword.isEmpty()
                                || product.getName()
                                        .toLowerCase(Locale.ROOT)
                                        .contains(normalizedKeyword)
                                || product.getProductCode()
                                        .toLowerCase(Locale.ROOT)
                                        .contains(normalizedKeyword))
                        .toList();

        // Lấy số lượng tồn kho của từng sản phẩm.
        // Dùng mã sản phẩm dạng String làm khóa Map.
        Map<String, Integer> stockQuantities = new HashMap<>();

        for (HouseholdProduct product : products) {

            int stock = inventoryService.getStockQuantity(product);

            stockQuantities.put(
                    product.getId().toString(),
                    stock);
        }

        // Truyền dữ liệu sang Thymeleaf.
        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);
        model.addAttribute("stockQuantities", stockQuantities);

        model.addAttribute(
                "cartItemCount",
                salesService.getCartItemCount(username));

        return "sales/list";
    }

    /**
     * UC-13: Hiển thị giỏ hàng hiện tại.
     */
    @GetMapping("/cart")
    public String showCart(
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        salesService.loadCartForUser(username);

        model.addAttribute(
                "cartItems",
                salesService.getCartItems(username));

        model.addAttribute(
                "cartTotal",
                salesService.getCartTotal(username));

        model.addAttribute(
                "cartItemCount",
                salesService.getCartItemCount(username));

        return "sales/cart";
    }

    /**
     * UC-12: Thêm sản phẩm vào giỏ hàng.
     */
    @PostMapping("/cart/add")
    public String addToCart(
            Authentication authentication,

            @RequestParam("productId")
            ProductIdentifier productId,

            @RequestParam(defaultValue = "1")
            int quantity,

            RedirectAttributes redirectAttributes) {

        try {

            salesService.addToCart(
                    authentication.getName(),
                    productId,
                    quantity);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã thêm sản phẩm vào giỏ hàng.");

        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());
        }

        return "redirect:/sales";
    }

    /**
     * UC-13: Cập nhật số lượng sản phẩm trong giỏ.
     */
    @PostMapping("/cart/update")
    public String updateCartQuantity(
            Authentication authentication,

            @RequestParam("productId")
            ProductIdentifier productId,

            @RequestParam("quantity")
            int quantity,

            RedirectAttributes redirectAttributes) {

        try {

            salesService.updateCartQuantity(
                    authentication.getName(),
                    productId,
                    quantity);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã cập nhật số lượng sản phẩm.");

        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());
        }

        return "redirect:/sales/cart";
    }

    /**
     * UC-13: Xóa sản phẩm khỏi giỏ hàng.
     */
    @PostMapping("/cart/remove")
    public String removeFromCart(
            Authentication authentication,

            @RequestParam("productId")
            ProductIdentifier productId,

            RedirectAttributes redirectAttributes) {

        try {

            salesService.removeFromCart(
                    authentication.getName(),
                    productId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã xóa sản phẩm khỏi giỏ hàng.");

        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());
        }

        return "redirect:/sales/cart";
    }

    /**
     * UC-14, UC-16, UC-17, UC-18:
     *
     * Tiếp nhận yêu cầu xác nhận bán hàng.
     *
     * SalesService thực hiện:
     * - Kiểm tra giao dịch.
     * - Lựa chọn PaymentStrategy.
     * - Tạo và lưu đơn hàng.
     * - Thực hiện thanh toán mô phỏng.
     * - Hoàn tất hoặc hủy đơn hàng.
     */
    @PostMapping("/checkout")
    public String checkout(
            Authentication authentication,

            @RequestParam("paymentCode")
            String paymentCode,

            RedirectAttributes redirectAttributes) {

        try {

            // Chuyển nghiệp vụ checkout sang SalesService.
            Order order = salesService.checkout(
                    authentication.getName(),
                    paymentCode);

            // Trường hợp thanh toán thất bại.
            if (order.isCanceled()) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Thanh toán không thành công. "
                        + "Đơn hàng "
                        + order.getId()
                        + " đã được lưu với trạng thái Đã hủy. "
                        + "Giỏ hàng và tồn kho được giữ nguyên.");

            } else if (order.isCompleted()) {

                // Trường hợp thanh toán thành công.
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Thanh toán thành công! "
                        + "Đơn hàng "
                        + order.getId()
                        + " đã được hoàn tất.");

            } else {

                throw new IllegalStateException(
                        "Trạng thái đơn hàng sau thanh toán không hợp lệ.");
            }

            return "redirect:/orders";

        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());

            // Nếu kiểm tra giao dịch thất bại,
            // giữ giỏ hàng để người dùng điều chỉnh.
            return "redirect:/sales/cart";
        }
    }
}
