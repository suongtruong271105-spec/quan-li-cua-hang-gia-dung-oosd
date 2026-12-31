package com.householdstore.service;

import java.util.List;
import java.util.Optional;

import javax.money.MonetaryAmount;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.householdstore.config.CartSessionState;
import com.householdstore.domain.HouseholdProduct;

/**
 * Xử lý nghiệp vụ giỏ hàng và bán hàng.
 * Thành viên 3 - UC12 đến UC20.
 */
@Service
public class SalesService {

    private final Cart cart;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final PersistentCartService persistentCartService;
    private final CartSessionState cartSessionState;

    public SalesService(
            Cart cart,
            ProductService productService,
            InventoryService inventoryService,
            PersistentCartService persistentCartService,
            CartSessionState cartSessionState) {

        this.cart = cart;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.persistentCartService = persistentCartService;
        this.cartSessionState = cartSessionState;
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
     * targetQuantity là số lượng cuối cùng người dùng muốn có.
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
     * Tính tổng tiền giỏ hàng phía máy chủ.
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
     * Kiểm tra giỏ hàng trước khi thanh toán.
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

    /**
     * Xóa các dòng giỏ hàng đã lưu trong H2.
     *
     * Phương thức này được gọi trong transaction checkout.
     */
    public void deletePersistedCart(String username) {

        ensureCartLoaded(username);

        persistentCartService.deleteCart(username);
    }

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