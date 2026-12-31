package com.householdstore.controller;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.householdstore.domain.StockReceipt;
import com.householdstore.service.InventoryItemView;
import com.householdstore.service.InventoryService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller xử lý các màn hình quản lý tồn kho (UC-09),
 * nhập thêm hàng (UC-10) và tra cứu lịch sử nhập hàng (UC-11).
 */
@Controller
public class InventoryController {

    private static final DateTimeFormatter DISPLAY_TIME_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /**
     * UC-09: Xem danh sách tồn kho (MANAGER và STAFF đều truy cập được).
     * Cảnh báo tồn kho thấp (EX-03, BR-20) chỉ hiển thị cho MANAGER.
     */
    @GetMapping("/inventory")
    public String listInventory(
            @RequestParam(name = "keyword", required = false) String keyword,
            Authentication authentication,
            Model model) {

        boolean isManager = hasRole(authentication, "ROLE_MANAGER");
        List<InventoryItemView> items = inventoryService.getInventoryItems(keyword);

        model.addAttribute("inventoryItems", items);
        model.addAttribute("keyword", keyword == null ? "" : keyword.trim());
        model.addAttribute("isManager", isManager);
        model.addAttribute("lowStockThreshold", InventoryService.LOW_STOCK_THRESHOLD);
        model.addAttribute("lowStockCount",
                isManager ? inventoryService.countLowStockActiveProducts() : 0L);

        return "inventory/list";
    }

    /**
     * UC-10: Mở biểu mẫu nhập thêm hàng (chỉ MANAGER - bảo vệ bởi SecurityConfig /manager/**).
     */
    @GetMapping("/manager/inventory/import")
    public String showImportForm(
            @RequestParam(name = "productCode", required = false) String productCode,
            Model model) {

        StockImportForm form = new StockImportForm();
        if (productCode != null && !productCode.isBlank()) {
            form.setProductCode(productCode.trim());
        }

        populateImportModel(model, form, Map.of(), null);
        return "inventory/import";
    }

    /**
     * UC-10: Xác nhận nhập thêm hàng (chỉ MANAGER).
     */
    @PostMapping("/manager/inventory/import")
    public String processImport(
            @ModelAttribute("importForm") StockImportForm form,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        String productCode = form.getProductCode() == null ? "" : form.getProductCode().trim();
        if (productCode.isEmpty()) {
            fieldErrors.put("productCode", "Vui lòng chọn một sản phẩm hợp lệ.");
        }

        Integer parsedQuantity = null;
        String rawQuantity = form.getQuantity() == null ? "" : form.getQuantity().trim();
        if (rawQuantity.isEmpty()) {
            fieldErrors.put("quantity", "Số lượng nhập phải là số nguyên dương.");
        } else if (!rawQuantity.matches("^-?\\d+$")) {
            fieldErrors.put("quantity", "Số lượng nhập phải là số nguyên dương.");
        } else {
            try {
                int qty = Integer.parseInt(rawQuantity);
                if (qty <= 0) {
                    fieldErrors.put("quantity", "Số lượng nhập phải là số nguyên dương.");
                } else {
                    parsedQuantity = qty;
                }
            } catch (NumberFormatException ex) {
                fieldErrors.put("quantity", "Số lượng nhập vượt quá giới hạn cho phép.");
            }
        }

        BigDecimal parsedImportPrice = null;
        String rawPrice = form.getImportPrice() == null ? "" : form.getImportPrice().trim();
        if (rawPrice.isEmpty()) {
            fieldErrors.put("importPrice", "Đơn giá nhập phải là số lớn hơn 0.");
        } else {
            try {
                BigDecimal price = new BigDecimal(rawPrice);
                if (price.compareTo(BigDecimal.ZERO) <= 0) {
                    fieldErrors.put("importPrice", "Đơn giá nhập phải là số lớn hơn 0.");
                } else if (price.stripTrailingZeros().scale() > 0) {
                    fieldErrors.put("importPrice", "Đơn giá nhập (VNĐ) phải là số nguyên dương.");
                } else {
                    parsedImportPrice = price.setScale(0);
                }
            } catch (NumberFormatException ex) {
                fieldErrors.put("importPrice", "Đơn giá nhập phải là số lớn hơn 0.");
            }
        }

        if (!fieldErrors.isEmpty()) {
            populateImportModel(model, form, fieldErrors,
                    "Vui lòng kiểm tra lại các thông tin nhập hàng.");
            return "inventory/import";
        }

        try {
            StockReceipt receipt = inventoryService.importStock(
                    productCode,
                    parsedQuantity,
                    parsedImportPrice,
                    authentication.getName());

            int newStockQuantity = inventoryService.getStockQuantity(receipt.getProduct());

            redirectAttributes.addFlashAttribute("successMessage",
                    "Nhập hàng thành công! Phiếu nhập " + receipt.getReceiptCode()
                            + " đã được lưu và tồn kho đã được cập nhật.");
            redirectAttributes.addFlashAttribute("lastReceiptCode", receipt.getReceiptCode());
            redirectAttributes.addFlashAttribute("lastProductCode", receipt.getProduct().getProductCode());
            redirectAttributes.addFlashAttribute("lastProductName", receipt.getProduct().getName());
            redirectAttributes.addFlashAttribute("lastQuantity", receipt.getQuantity());
            redirectAttributes.addFlashAttribute("lastImportPrice", receipt.getImportPrice());
            redirectAttributes.addFlashAttribute("lastTotalAmount", receipt.getTotalAmount());
            redirectAttributes.addFlashAttribute("lastImportDate",
                    receipt.getImportDate().format(DISPLAY_TIME_FMT));
            redirectAttributes.addFlashAttribute("lastPerformedBy",
                    receipt.getPerformedBy().getUsername());
            redirectAttributes.addFlashAttribute("lastNewStock", newStockQuantity);

            return "redirect:/inventory";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            populateImportModel(model, form, fieldErrors, ex.getMessage());
            return "inventory/import";
        }
    }

    /**
     * UC-11: Tra cứu lịch sử nhập hàng (chỉ MANAGER).
     */
    @GetMapping("/manager/inventory/receipts")
    public String listReceipts(
            @RequestParam(name = "productCode", required = false) String productCode,
            Model model) {

        String selectedProductCode = productCode == null ? "" : productCode.trim();
        List<StockReceipt> receipts = inventoryService.getStockReceipts(selectedProductCode);

        model.addAttribute("receipts", receipts);
        model.addAttribute("products", inventoryService.getAllProductsSorted());
        model.addAttribute("selectedProductCode", selectedProductCode);

        return "inventory/receipts";
    }

    private void populateImportModel(
            Model model,
            StockImportForm form,
            Map<String, String> fieldErrors,
            String errorMessage) {

        model.addAttribute("importForm", form);
        model.addAttribute("activeItems", inventoryService.getActiveInventoryItems());
        model.addAttribute("fieldErrors", fieldErrors);
        model.addAttribute("errorMessage", errorMessage);
    }

    private boolean hasRole(Authentication authentication, String roleName) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(auth -> roleName.equals(auth.getAuthority()));
    }
    
    
    /**
     * Form dữ liệu cho biểu mẫu nhập thêm hàng (UC-10).
     * Giữ kiểu String cho số lượng và đơn giá để kiểm tra lỗi nhập liệu chi tiết
     * (rỗng, nhập chữ, nhập số thập phân) và giữ lại dữ liệu hợp lệ khi báo lỗi.
     */
    public static class StockImportForm {

        private String productCode = "";
        private String quantity = "";
        private String importPrice = "";

        public String getProductCode() {
            return productCode;
        }

        public void setProductCode(String productCode) {
            this.productCode = productCode;
        }

        public String getQuantity() {
            return quantity;
        }

        public void setQuantity(String quantity) {
            this.quantity = quantity;
        }

        public String getImportPrice() {
            return importPrice;
        }

        public void setImportPrice(String importPrice) {
            this.importPrice = importPrice;
        }
    }
}