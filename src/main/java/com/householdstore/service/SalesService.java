package com.householdstore.service;

import java.util.List;
import java.util.Optional;

import javax.money.MonetaryAmount;

import org.javamoney.moneta.Money;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.householdstore.config.CartSessionState;
import com.householdstore.domain.HouseholdProduct;
import com.householdstore.service.payment.PaymentStrategy;

/**
 * Xử lý nghiệp vụ giỏ hàng và bán hàng.
 *
 * Áp dụng Strategy Pattern cho nghiệp vụ thanh toán mô phỏng.
 */
@Service
public class SalesService {

    private final Cart cart;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final PersistentCartService persistentCartService;
    private final CartSessionState cartSessionState;

    // Các thành phần phục vụ nghiệp vụ bán hàng.
    private final OrderManagement<Order> orderManagement;
    private final UserAccountManagement userAccountManagement;

    // Danh sách chiến lược thanh toán do Spring quản lý.
    private final List<PaymentStrategy> paymentStrategies;

    public SalesService(
            Cart cart,
            ProductService productService,
            InventoryService inventoryService,
            PersistentCartService persistentCartService,
            CartSessionState cartSessionState,
            OrderManagement<Order> orderManagement,
            UserAccountManagement userAccountManagement,
            List<PaymentStrategy> paymentStrategies) {

        this.cart = cart;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.persistentCartService = persistentCartService;
        this.cartSessionState = cartSessionState;

        this.orderManagement = orderManagement;
        this.userAccountManagement = userAccountManagement;
        this.paymentStrategies = paymentStrategies;
    }

    /**
     * Khôi phục giỏ hàng của tài khoản vào Cart Salespoint.
     * Chỉ khôi phục lại khi tài khoản hiện tại khác tài khoản
     * đang sở hữu Cart trong Session.
     */
    public void loadCartForUser(String username) {
        ensureCartLoaded(username);
    }

    /**
     * UC-12: Thêm sản phẩm vào giỏ hàng.
     */
    @Transactional
    public void addToCart(
            String username,
            ProductIdentifier productId,
            int quantity) {

        ensureCartLoaded(username);

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Số lượng thêm vào giỏ phải lớn hơn 0.");
        }

        HouseholdProduct product =
                findActiveProduct(productId);

        int currentQuantity =
                getCartQuantity(productId);

        int requestedQuantity;

        try {
            requestedQuantity = Math.addExact(
                    currentQuantity,
                    quantity);

        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Số lượng sản phẩm vượt quá giới hạn.");
        }

        // Nếu sản phẩm đã có trong giỏ, kiểm tra giá gốc.
        findCartItem(productId).ifPresent(
                item -> checkPriceUnchanged(
                        username,
                        item,
                        product));

        checkStock(product, requestedQuantity);

        // Thêm sản phẩm bằng Cart của Salespoint.
        cart.addOrUpdateItem(
                product,
                (long) quantity);

        // Lưu trạng thái mới xuống H2.
        persistentCartService.saveCart(
                username,
                cart);
    }

    /**
     * UC-13: Xóa sản phẩm khỏi giỏ hàng.
     */
    @Transactional
    public void removeFromCart(
            String username,
            ProductIdentifier productId) {

        ensureCartLoaded(username);

        CartItem item = findCartItem(productId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Sản phẩm không tồn tại trong giỏ hàng."));

        cart.removeItem(item.getId());

        persistentCartService.saveCart(
                username,
                cart);
    }

    /**
     * UC-13: Cập nhật số lượng sản phẩm trong giỏ.
     *
     * targetQuantity là số lượng cuối cùng
     * người dùng muốn có.
     */
    @Transactional
    public void updateCartQuantity(
            String username,
            ProductIdentifier productId,
            int targetQuantity) {

        ensureCartLoaded(username);

        if (targetQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Số lượng phải lớn hơn 0. "
                    + "Hãy sử dụng chức năng xóa sản phẩm.");
        }

        HouseholdProduct product =
                findActiveProduct(productId);

        CartItem item = findCartItem(productId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Sản phẩm không tồn tại trong giỏ hàng."));

        checkPriceUnchanged(
                username,
                item,
                product);

        int currentQuantity = item.getQuantity()
                .getAmount()
                .intValueExact();

        checkStock(product, targetQuantity);

        // Cart.addOrUpdateItem cộng số lượng,
        // nên chỉ truyền phần chênh lệch.
        long difference =
                (long) targetQuantity - currentQuantity;

        cart.addOrUpdateItem(
                product,
                difference);

        persistentCartService.saveCart(
                username,
                cart);
    }

    /**
     * Lấy danh sách mặt hàng trong giỏ.
     */
    public List<CartItem> getCartItems(String username) {
        ensureCartLoaded(username);
        return cart.toList();
    }

    /**
     * UC-13: Tính tổng tiền giỏ hàng phía máy chủ.
     */
    public MonetaryAmount getCartTotal(String username) {
        ensureCartLoaded(username);
        return cart.getPrice();
    }

    /**
     * Lấy số loại sản phẩm trong giỏ.
     */
    public int getCartItemCount(String username) {
        ensureCartLoaded(username);
        return cart.getNumberOfItems();
    }

    /**
     * UC-15: Kiểm tra giỏ hàng trước khi thanh toán.
     */
    public void validateCart(String username) {

        ensureCartLoaded(username);

        if (cart.isEmpty()) {
            throw new IllegalStateException(
                    "Giỏ hàng đang trống.");
        }

        for (CartItem item : cart) {

            ProductIdentifier productId =
                    item.getProduct().getId();

            HouseholdProduct product =
                    findActiveProduct(productId);

            checkPriceUnchanged(
                    username,
                    item,
                    product);

            int quantity = item.getQuantity()
                    .getAmount()
                    .intValueExact();

            if (quantity <= 0) {
                throw new IllegalStateException(
                        "Số lượng sản phẩm trong giỏ không hợp lệ.");
            }

            checkStock(product, quantity);
        }
    }

    // =====================================================
    // STRATEGY PATTERN - UC-16: THANH TOÁN MÔ PHỎNG
    // =====================================================

    /**
     * Tìm chiến lược thanh toán theo mã phương thức.
     *
     * CASH: Tiền mặt.
     * TRANSFER: Chuyển khoản mô phỏng.
     */
    private PaymentStrategy findPaymentStrategy(
            String paymentCode) {

        if (paymentCode == null || paymentCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Vui lòng chọn phương thức thanh toán.");
        }

        return paymentStrategies.stream()
                .filter(strategy ->
                        strategy.getCode().equalsIgnoreCase(
                                paymentCode.trim()))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Phương thức thanh toán không hợp lệ."));
    }

    /**
     * Xác định tài khoản thực hiện giao dịch.
     */
    private UserAccount findUser(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Tài khoản đăng nhập không hợp lệ.");
        }

        return userAccountManagement
                .findByUsername(username)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy tài khoản người dùng."));
    }

    // =====================================================
    // UC-14: BÁN HÀNG
    // UC-17: LƯU ĐƠN HÀNG
    // UC-18: CẬP NHẬT TỒN KHO
    // =====================================================

    /**
     * Xác nhận bán hàng và hoàn tất giao dịch.
     *
     * Luồng thành công:
     * OPEN -> PAID -> COMPLETED.
     *
     * Luồng thất bại:
     * OPEN -> CANCELED.
     *
     * Tồn kho chỉ được cập nhật khi đơn hàng hoàn tất.
     */
    @Transactional(rollbackFor = Exception.class)
    public Order checkout(
            String username,
            String paymentCode) {

        // Bước 1: Khôi phục giỏ hàng của tài khoản.
        ensureCartLoaded(username);

        // Bước 2: Kiểm tra tính hợp lệ của giao dịch.
        validateCart(username);

        // Bước 3: Xác định người thực hiện giao dịch.
        UserAccount cashier = findUser(username);

        // Bước 4: Lựa chọn chiến lược thanh toán.
        PaymentStrategy paymentStrategy =
                findPaymentStrategy(paymentCode);

        // Bước 5: Tạo đơn hàng từ Cart Salespoint.
        Order order = cart.createOrderFor(
                cashier.getId());

        /*
         * Bước 6: Điều chỉnh tiền tệ.
         *
         * Salespoint 11.0.0 có thể sử dụng EUR mặc định
         * nếu danh sách ChargeLine rỗng.
         *
         * Dòng 0 VND giúp tổng tiền đơn hàng thống nhất
         * với tiền tệ VND đang dùng trong hệ thống.
         */
        order.addChargeLine(
                Money.of(0, "VND"),
                "Currency alignment (0 VND)");

        // Bước 7: Gắn phương thức thanh toán vào đơn hàng.
        order.setPaymentMethod(
                paymentStrategy.getPaymentMethod());

        // Bước 8: Lưu đơn hàng ở trạng thái OPEN.
        order = orderManagement.save(order);

        // Bước 9: Thực hiện thanh toán mô phỏng
        // thông qua Strategy Pattern.
        boolean paymentSuccessful =
                paymentStrategy.pay(order.getTotal());

        /*
         * NHÁNH 1: THANH TOÁN THẤT BẠI.
         */
        if (!paymentSuccessful) {

            boolean canceled =
                    orderManagement.cancelOrder(
                            order,
                            "Thanh toán mô phỏng thất bại.");

            if (!canceled) {
                throw new IllegalStateException(
                        "Không thể hủy đơn hàng sau khi thanh toán thất bại.");
            }

            // Giữ nguyên giỏ hàng.
            // Không gọi completeOrder().
            // Tồn kho không bị giảm.
            return order;
        }

        /*
         * NHÁNH 2: THANH TOÁN THÀNH CÔNG.
         */

        // Bước 10: Xác nhận đơn hàng đã thanh toán.
        boolean paid = orderManagement.payOrder(order);

        if (!paid) {
            throw new IllegalStateException(
                    "Salespoint không thể xác nhận thanh toán.");
        }

        // Bước 11: Hoàn tất đơn hàng.
        //
        // Salespoint xử lý sự kiện hoàn tất đơn hàng,
        // bao gồm cơ chế cập nhật tồn kho.
        //
        // Không gọi inventoryService.decreaseStock()
        // ở đây để tránh giảm tồn kho hai lần.
        orderManagement.completeOrder(order);

        // Bước 12: Xóa giỏ hàng đã lưu trong H2.
        // Thao tác này thuộc transaction checkout.
        deletePersistedCart(username);

        // Bước 13: Chỉ xóa Cart trong Session sau commit.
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
     * Xóa các dòng giỏ hàng đã lưu trong H2.
     *
     * Chỉ được gọi sau khi đơn hàng đã hoàn tất.
     */
    public void deletePersistedCart(String username) {

        ensureCartLoaded(username);

        persistentCartService.deleteCart(username);
    }

    // =====================================================
    // CÁC PHƯƠNG THỨC HỖ TRỢ GIỎ HÀNG
    // =====================================================

    /**
     * Đảm bảo Cart trong Session thuộc đúng tài khoản.
     */
    private void ensureCartLoaded(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Tài khoản đăng nhập không hợp lệ.");
        }

        String currentOwner =
                cartSessionState.getOwnerUsername();

        if (!username.equals(currentOwner)) {

            persistentCartService.restoreCart(
                    username,
                    cart);

            cartSessionState.setOwnerUsername(username);
        }
    }

    /**
     * Tìm sản phẩm và bảo đảm sản phẩm đang kinh doanh.
     */
    private HouseholdProduct findActiveProduct(
            ProductIdentifier productId) {

        if (productId == null) {
            throw new IllegalArgumentException(
                    "Mã sản phẩm không hợp lệ.");
        }

        HouseholdProduct product =
                productService.findById(productId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Sản phẩm không tồn tại."));

        if (!product.isActive()) {
            throw new IllegalStateException(
                    "Sản phẩm "
                    + product.getProductCode()
                    + " đã ngừng kinh doanh.");
        }

        return product;
    }

    /**
     * Tìm mặt hàng tương ứng trong Cart Salespoint.
     */
    private Optional<CartItem> findCartItem(
            ProductIdentifier productId) {

        return cart.stream()
                .filter(item ->
                        item.getProduct()
                                .getId()
                                .equals(productId))
                .findFirst();
    }

    /**
     * Lấy số lượng hiện tại của sản phẩm trong giỏ.
     */
    private int getCartQuantity(
            ProductIdentifier productId) {

        return cart.getQuantity(productId)
                .getAmount()
                .intValueExact();
    }

    /**
     * Kiểm tra giá hiện tại có khác giá tại thời điểm
     * sản phẩm được thêm vào giỏ hay không.
     */
    private void checkPriceUnchanged(
            String username,
            CartItem item,
            HouseholdProduct currentProduct) {

        String productIdentifier =
                item.getProduct().getId().toString();

        MonetaryAmount expectedPrice =
                persistentCartService.getStoredUnitPrice(
                        username,
                        productIdentifier)
                        .orElse(item.getProduct().getPrice());

        if (!currentProduct.getPrice()
                .isEqualTo(expectedPrice)) {

            throw new IllegalStateException(
                    "Giá sản phẩm "
                    + currentProduct.getName()
                    + " đã thay đổi. "
                    + "Vui lòng xóa sản phẩm khỏi giỏ "
                    + "và thêm lại để cập nhật giá.");
        }
    }

    /**
     * Kiểm tra số lượng tồn kho.
     */
    private void checkStock(
            HouseholdProduct product,
            int requiredQuantity) {

        int availableQuantity =
                inventoryService.getStockQuantity(product);

        if (!inventoryService.hasEnoughStock(
                product,
                requiredQuantity)) {

            throw new IllegalStateException(
                    "Sản phẩm "
                    + product.getName()
                    + " không đủ tồn kho. "
                    + "Số lượng cần: "
                    + requiredQuantity
                    + ", số lượng còn: "
                    + availableQuantity + ".");
        }
    }
}