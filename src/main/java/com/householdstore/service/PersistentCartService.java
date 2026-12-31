package com.householdstore.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.money.MonetaryAmount;

import org.javamoney.moneta.Money;
import org.salespointframework.catalog.Product;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.domain.SavedCartItem;
import com.householdstore.repository.SavedCartItemRepository;

/**
 * Lưu và khôi phục nội dung Cart của Salespoint theo tài khoản.
 */
@Service
public class PersistentCartService {

    private final SavedCartItemRepository repository;
    private final ProductService productService;

    public PersistentCartService(
            SavedCartItemRepository repository,
            ProductService productService) {

        this.repository = repository;
        this.productService = productService;
    }

    /**
     * Khôi phục giỏ hàng từ H2 vào Cart của Salespoint.
     */
    @Transactional
    public void restoreCart(
            String username,
            Cart cart) {

        cart.clear();

        List<SavedCartItem> savedItems =
                repository.findByOwnerUsernameOrderByIdAsc(
                        username);

        List<SavedCartItem> invalidItems =
                new ArrayList<>();

        for (SavedCartItem savedItem : savedItems) {

            if (savedItem.getQuantity() <= 0) {
                invalidItems.add(savedItem);
                continue;
            }

            ProductIdentifier productId =
                    ProductIdentifier.of(
                            savedItem.getProductIdentifier());

            Optional<HouseholdProduct> product =
                    productService.findById(productId);

            if (product.isEmpty()) {
                invalidItems.add(savedItem);
                continue;
            }

            cart.addOrUpdateItem(
                    product.get(),
                    (long) savedItem.getQuantity()
            );
        }

        // Dọn các dòng giỏ hàng tham chiếu sản phẩm không còn tồn tại.
        if (!invalidItems.isEmpty()) {
            repository.deleteAll(invalidItems);
        }
    }

    /**
     * Đồng bộ Cart hiện tại xuống H2.
     *
     * Cập nhật các dòng đã tồn tại, thêm dòng mới và xóa
     * những dòng không còn trong Cart.
     */
    @Transactional
    public void saveCart(
            String username,
            Cart cart) {

        List<SavedCartItem> existingItems =
                repository.findByOwnerUsernameOrderByIdAsc(
                        username);

        Map<String, SavedCartItem> existingByProduct =
                new HashMap<>();

        for (SavedCartItem item : existingItems) {
            existingByProduct.put(
                    item.getProductIdentifier(),
                    item);
        }

        Set<String> currentProductIds =
                new HashSet<>();

        for (CartItem cartItem : cart) {

            Product product = cartItem.getProduct();

            String productId =
                    product.getId().toString();

            int quantity = cartItem.getQuantity()
                    .getAmount()
                    .intValueExact();

            if (quantity <= 0) {
                throw new IllegalStateException(
                        "Số lượng sản phẩm trong giỏ không hợp lệ.");
            }

            BigDecimal unitPrice = product.getPrice()
                    .getNumber()
                    .numberValue(BigDecimal.class);

            String currencyCode = product.getPrice()
                    .getCurrency()
                    .getCurrencyCode();

            SavedCartItem savedItem =
                    existingByProduct.get(productId);

            if (savedItem == null) {

                savedItem = new SavedCartItem(
                        username,
                        productId,
                        quantity,
                        unitPrice,
                        currencyCode
                );

            } else {

                savedItem.updateSnapshot(
                        quantity,
                        unitPrice,
                        currencyCode
                );
            }

            repository.save(savedItem);
            currentProductIds.add(productId);
        }

        // Xóa khỏi H2 những sản phẩm đã bị xóa khỏi Cart.
        for (SavedCartItem existing : existingItems) {

            if (!currentProductIds.contains(
                    existing.getProductIdentifier())) {

                repository.delete(existing);
            }
        }
    }

    /**
     * Lấy giá gốc đã lưu để kiểm tra sản phẩm có đổi giá không.
     */
    @Transactional(readOnly = true)
    public Optional<MonetaryAmount> getStoredUnitPrice(
            String username,
            String productIdentifier) {

        return repository
                .findByOwnerUsernameAndProductIdentifier(
                        username,
                        productIdentifier)
                .map(item -> Money.of(
                        item.getUnitPrice(),
                        item.getCurrencyCode()));
    }

    /**
     * Xóa dữ liệu giỏ hàng đã lưu của một tài khoản.
     *
     * Được gọi trong transaction thanh toán.
     * Nếu checkout rollback, thao tác xóa này cũng rollback.
     */
    @Transactional
    public void deleteCart(String username) {

        List<SavedCartItem> savedItems =
                repository.findByOwnerUsernameOrderByIdAsc(
                        username);

        repository.deleteAll(savedItems);
    }
}