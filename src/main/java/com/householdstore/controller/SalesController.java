package com.householdstore.controller;

import java.util.List;
import java.util.Locale;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.service.ProductService;
import com.householdstore.service.SalesService;

/**
 * Controller xử lý giao diện bán hàng và giỏ hàng.
 * Thành viên 3 - UC12 đến UC20.
 */
@Controller
@RequestMapping("/sales")
public class SalesController {

    private final ProductService productService;
    private final SalesService salesService;

    public SalesController(
            ProductService productService,
            SalesService salesService) {

        this.productService = productService;
        this.salesService = salesService;
    }

    /**
     * UC-12: Hiển thị danh sách sản phẩm phục vụ bán hàng.
     */
    @GetMapping
    public String showSalesPage(
            @RequestParam(defaultValue = "") String keyword,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        salesService.loadCartForUser(username);

        String normalizedKeyword = keyword.trim()
                .toLowerCase(Locale.ROOT);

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

        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);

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
}