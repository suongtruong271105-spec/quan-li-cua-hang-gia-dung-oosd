package com.householdstore.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.domain.StockReceipt;
import com.householdstore.dto.InventoryItemView;
import com.householdstore.repository.HouseholdCatalog;
import com.householdstore.repository.StockReceiptRepository;

import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service quản lý nghiệp vụ tồn kho và nhập hàng (UC-09, UC-10, UC-11, BR-28).
 */
@Service
public class InventoryService {

    public static final int LOW_STOCK_THRESHOLD = 5;
    public static final int MAX_IMPORT_QUANTITY = 1_000_000;
    public static final BigDecimal MAX_IMPORT_PRICE = new BigDecimal("1000000000000");
    public static final BigDecimal MAX_TOTAL_AMOUNT = new BigDecimal("999999999999999");

    private static final Role MANAGER_ROLE = Role.of("MANAGER");
    private static final DateTimeFormatter RECEIPT_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final UniqueInventory<UniqueInventoryItem> inventory;
    private final HouseholdCatalog householdCatalog;
    private final StockReceiptRepository stockReceiptRepository;
    private final UserAccountManagement userAccountManagement;

    public InventoryService(
            UniqueInventory<UniqueInventoryItem> inventory,
            HouseholdCatalog householdCatalog,
            StockReceiptRepository stockReceiptRepository,
            UserAccountManagement userAccountManagement) {

        this.inventory = inventory;
        this.householdCatalog = householdCatalog;
        this.stockReceiptRepository = stockReceiptRepository;
        this.userAccountManagement = userAccountManagement;
    }

    /**
     * BR-28: Khởi tạo bản ghi tồn kho mặc định bằng 0 cho sản phẩm mới (UC-06).
     * Thành viên 1 gọi phương thức này ngay sau khi lưu sản phẩm mới vào HouseholdCatalog.
     */
    @Transactional(rollbackFor = Exception.class)
    public UniqueInventoryItem initializeStock(HouseholdProduct product) {
        Objects.requireNonNull(product, "Sản phẩm không được để trống.");

        return inventory.findByProduct(product)
                .orElseGet(() -> inventory.save(
                        new UniqueInventoryItem(product, Quantity.of(0))));
    }

    /**
     * UC-09: Lấy toàn bộ danh sách tồn kho (có hỗ trợ tìm kiếm theo mã hoặc tên sản phẩm).
     */
    @Transactional(readOnly = true)
    public List<InventoryItemView> getInventoryItems(String keyword) {
        String normalized = keyword == null ? "" : keyword.trim().toLowerCase();

        return householdCatalog.findAll().stream()
                .filter(product -> normalized.isEmpty()
                        || product.getProductCode().toLowerCase().contains(normalized)
                        || product.getName().toLowerCase().contains(normalized))
                .sorted(Comparator.comparing(HouseholdProduct::getProductCode))
                .map(this::toInventoryItemView)
                .toList();
    }

    /**
     * Lấy danh sách sản phẩm đang kinh doanh kèm tồn kho để hiển thị trên biểu mẫu nhập hàng (UC-10).
     */
    @Transactional(readOnly = true)
    public List<InventoryItemView> getActiveInventoryItems() {
        return householdCatalog.findByActive(true).stream()
                .sorted(Comparator.comparing(HouseholdProduct::getProductCode))
                .map(this::toInventoryItemView)
                .toList();
    }

    /**
     * Đếm số sản phẩm đang kinh doanh có tồn kho <= 5 (EX-03, BR-20).
     */
    @Transactional(readOnly = true)
    public long countLowStockActiveProducts() {
        return householdCatalog.findByActive(true).stream()
                .filter(product -> getStockQuantity(product) <= LOW_STOCK_THRESHOLD)
                .count();
    }

    /**
     * Lấy số lượng tồn kho hiện tại của một sản phẩm.
     */
    @Transactional(readOnly = true)
    public int getStockQuantity(HouseholdProduct product) {
        Objects.requireNonNull(product, "Sản phẩm không được để trống.");

        return inventory.findByProduct(product)
                .map(item -> item.getQuantity().getAmount().intValue())
                .orElse(0);
    }

    /**
     * UC-10: Nhập thêm hàng cho sản phẩm đang kinh doanh.
     * Lưu phiếu nhập hàng và cập nhật tồn kho trong cùng một giao dịch nguyên tử (BR-26, NFR-04).
     * Giá bán hiện tại của sản phẩm và các phiếu nhập cũ hoàn toàn không bị thay đổi (BR-25, BR-27).
     */
    @Transactional(rollbackFor = Exception.class)
    public StockReceipt importStock(
            String productCode,
            int quantity,
            BigDecimal importPrice,
            String managerUsername) {

        // 1. Xác minh quyền MANAGER phía máy chủ (FR-02, NFR-03, BR-09)
        if (managerUsername == null || managerUsername.isBlank()) {
            throw new AccessDeniedException("Phiên đăng nhập không hợp lệ.");
        }

        UserAccount manager = userAccountManagement.findByUsername(managerUsername)
                .orElseThrow(() -> new AccessDeniedException("Không tìm thấy tài khoản thực hiện."));

        if (!manager.hasRole(MANAGER_ROLE)) {
            throw new AccessDeniedException("Chỉ Quản lý cửa hàng mới có quyền nhập thêm hàng.");
        }

        // 2. Kiểm tra sản phẩm tồn tại và đang kinh doanh (E2, E3, BR-30)
        if (productCode == null || productCode.isBlank()) {
            throw new IllegalArgumentException("Vui lòng chọn một sản phẩm hợp lệ.");
        }

        HouseholdProduct product = householdCatalog.findByProductCode(productCode.trim())
                .orElseThrow(() -> new IllegalArgumentException("Vui lòng chọn một sản phẩm hợp lệ."));

        if (!product.isActive()) {
            throw new IllegalStateException(
                    "Không thể nhập hàng cho sản phẩm đã ngừng kinh doanh; "
                            + "vui lòng cập nhật lại trạng thái trước khi nhập.");
        }

        // 3. Kiểm tra số lượng nhập (BR-14, E4, E6)
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng nhập phải là số nguyên dương.");
        }
        if (quantity > MAX_IMPORT_QUANTITY) {
            throw new IllegalArgumentException(
                    "Số lượng nhập vượt quá giới hạn cho phép (" + MAX_IMPORT_QUANTITY + ").");
        }

        // 4. Kiểm tra đơn giá nhập (BR-23, E5, E6)
        if (importPrice == null || importPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Đơn giá nhập phải là số lớn hơn 0.");
        }
        if (importPrice.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Đơn giá nhập (VNĐ) phải là số nguyên dương.");
        }
        if (importPrice.compareTo(MAX_IMPORT_PRICE) > 0) {
            throw new IllegalArgumentException("Đơn giá nhập vượt quá giới hạn cho phép.");
        }

        BigDecimal normalizedImportPrice = importPrice.setScale(0);
        BigDecimal totalAmount = normalizedImportPrice.multiply(BigDecimal.valueOf(quantity));
        if (totalAmount.compareTo(MAX_TOTAL_AMOUNT) > 0) {
            throw new IllegalArgumentException("Thành tiền nhập vượt quá giới hạn lưu trữ cho phép.");
        }

        // 5. Tạo và lưu phiếu nhập hàng mới ở phía máy chủ (BR-24, BR-25)
        LocalDateTime now = LocalDateTime.now();
        String receiptCode = generateUniqueReceiptCode(now);

        StockReceipt receipt = new StockReceipt(
                receiptCode,
                product,
                quantity,
                normalizedImportPrice,
                now,
                manager);

        StockReceipt savedReceipt = stockReceiptRepository.save(receipt);

        // 6. Cập nhật tăng tồn kho trong cùng transaction (BR-26)
        // Không chỉnh sửa sellingPrice của HouseholdProduct (BR-27)
        UniqueInventoryItem inventoryItem = inventory.findByProduct(product)
                .orElseGet(() -> new UniqueInventoryItem(product, Quantity.of(0)));

        inventoryItem.increaseQuantity(Quantity.of(quantity));
        inventory.save(inventoryItem);

        return savedReceipt;
    }

    /**
     * UC-11: Tra cứu lịch sử nhập hàng (toàn bộ hoặc lọc theo mã sản phẩm).
     */
    @Transactional(readOnly = true)
    public List<StockReceipt> getStockReceipts(String productCode) {
        if (productCode == null || productCode.isBlank()) {
            return stockReceiptRepository.findAllByOrderByImportDateDescIdDesc();
        }

        return householdCatalog.findByProductCode(productCode.trim())
                .map(stockReceiptRepository::findByProductOrderByImportDateDescIdDesc)
                .orElse(List.of());
    }

    /**
     * Lấy danh sách toàn bộ sản phẩm (đang kinh doanh và ngừng kinh doanh)
     * để phục vụ bộ lọc lịch sử nhập hàng (UC-11).
     */
    @Transactional(readOnly = true)
    public List<HouseholdProduct> getAllProductsSorted() {
        return householdCatalog.findAll().stream()
                .sorted(Comparator.comparing(HouseholdProduct::getProductCode))
                .toList();
    }

    /**
     * Hỗ trợ TV3 (luồng bán hàng): kiểm tra tồn kho có đáp ứng số lượng bán không (BR-05).
     */
    @Transactional(readOnly = true)
    public boolean hasEnoughStock(HouseholdProduct product, int requiredQuantity) {
        Objects.requireNonNull(product, "Sản phẩm không được để trống.");
        if (requiredQuantity <= 0) {
            return false;
        }
        return getStockQuantity(product) >= requiredQuantity;
    }

    /**
     * Hỗ trợ TV3 (luồng bán hàng): giảm tồn kho khi giao dịch bán hàng thành công (BR-07).
     * Lưu ý phối hợp: chỉ gọi khi không sử dụng cơ chế tự động trừ kho của Salespoint
     * để đảm bảo tồn kho chỉ bị giảm đúng một lần.
     */
    @Transactional(rollbackFor = Exception.class)
    public UniqueInventoryItem decreaseStock(HouseholdProduct product, int quantity) {
        Objects.requireNonNull(product, "Sản phẩm không được để trống.");
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng xuất bán phải là số nguyên dương.");
        }

        UniqueInventoryItem item = inventory.findByProduct(product)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy bản ghi tồn kho cho sản phẩm " + product.getProductCode()));

        Quantity toDecrease = Quantity.of(quantity);
        if (!item.getQuantity().isGreaterThanOrEqualTo(toDecrease)) {
            throw new IllegalStateException(
                    "Số lượng tồn kho của sản phẩm " + product.getName() + " không đủ.");
        }

        item.decreaseQuantity(toDecrease);
        return inventory.save(item);
    }

    private InventoryItemView toInventoryItemView(HouseholdProduct product) {
        int currentQty = getStockQuantity(product);
        String categories = String.join(", ", product.getCategories().toList());
        BigDecimal sellingPrice = product.getPrice().getNumber().numberValue(BigDecimal.class);
        boolean lowStock = product.isActive() && currentQty <= LOW_STOCK_THRESHOLD;

        return new InventoryItemView(
                product.getProductCode(),
                product.getName(),
                categories,
                product.getBrand(),
                product.getMaterial(),
                product.getSize(),
                sellingPrice,
                product.isActive(),
                currentQty,
                lowStock);
    }

    private String generateUniqueReceiptCode(LocalDateTime time) {
        String code;
        do {
            String suffix = UUID.randomUUID().toString()
                    .substring(0, 4)
                    .toUpperCase();
            code = "PN-" + time.format(RECEIPT_TIME_FMT) + "-" + suffix;
        } while (stockReceiptRepository.existsByReceiptCode(code));
        return code;
    }
}