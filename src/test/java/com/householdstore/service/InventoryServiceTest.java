package com.householdstore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.domain.StockReceipt;
import com.householdstore.repository.HouseholdCatalog;
import com.householdstore.repository.StockReceiptRepository;

import org.javamoney.moneta.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;

import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private UniqueInventory<UniqueInventoryItem> inventory;

    @Mock
    private HouseholdCatalog householdCatalog;

    @Mock
    private StockReceiptRepository stockReceiptRepository;

    @Mock
    private UserAccountManagement userAccountManagement;

    private InventoryService inventoryService;
    private HouseholdProduct activeProduct;
    private UserAccount managerAccount;
    private UserAccount staffAccount;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(
                inventory, householdCatalog, stockReceiptRepository, userAccountManagement);

        activeProduct = new HouseholdProduct(
                "GD001", "Nồi inox", Money.of(350000, "VND"), "Inox", "24 cm", "Sunhouse");

        managerAccount = mock(UserAccount.class);
        staffAccount = mock(UserAccount.class);
    }

    @Test
    void initializeStock_shouldCreateZeroQuantityForNewProduct() {
        when(inventory.findByProduct(activeProduct)).thenReturn(Optional.empty());
        when(inventory.save(any(UniqueInventoryItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UniqueInventoryItem created = inventoryService.initializeStock(activeProduct);

        assertThat(created.getQuantity()).isEqualTo(Quantity.of(0));
        verify(inventory).save(any(UniqueInventoryItem.class));
    }

    @Test
    void importStock_shouldSaveReceiptIncreaseStockAndKeepSellingPrice() {
        UniqueInventoryItem existingItem = new UniqueInventoryItem(activeProduct, Quantity.of(10));

        when(managerAccount.hasRole(Role.of("MANAGER"))).thenReturn(true);
        when(userAccountManagement.findByUsername("manager"))
                .thenReturn(Optional.of(managerAccount));
        when(householdCatalog.findByProductCode("GD001"))
                .thenReturn(Optional.of(activeProduct));
        when(stockReceiptRepository.existsByReceiptCode(any())).thenReturn(false);
        when(stockReceiptRepository.save(any(StockReceipt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventory.findByProduct(activeProduct)).thenReturn(Optional.of(existingItem));
        when(inventory.save(any(UniqueInventoryItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockReceipt receipt = inventoryService.importStock(
                "GD001", 5, new BigDecimal("220000"), "manager");

        assertThat(receipt.getQuantity()).isEqualTo(5);
        assertThat(receipt.getImportPrice()).isEqualByComparingTo("220000");
        assertThat(receipt.getTotalAmount()).isEqualByComparingTo("1100000");
        assertThat(existingItem.getQuantity()).isEqualTo(Quantity.of(15));
        // BR-27: Giá bán hiện tại không thay đổi
        assertThat(activeProduct.getPrice()).isEqualTo(Money.of(350000, "VND"));

        ArgumentCaptor<StockReceipt> captor = ArgumentCaptor.forClass(StockReceipt.class);
        verify(stockReceiptRepository).save(captor.capture());
        assertThat(captor.getValue().getReceiptCode()).startsWith("PN-");
        verify(inventory).save(existingItem);
    }

    @Test
    void importStock_shouldRejectStaffRole() {
        when(staffAccount.hasRole(Role.of("MANAGER"))).thenReturn(false);
        when(userAccountManagement.findByUsername("staff"))
                .thenReturn(Optional.of(staffAccount));

        assertThatThrownBy(() -> inventoryService.importStock(
                "GD001", 5, new BigDecimal("200000"), "staff"))
                .isInstanceOf(AccessDeniedException.class);

        verify(stockReceiptRepository, never()).save(any());
        verify(inventory, never()).save(any());
    }

    @Test
    void importStock_shouldRejectDiscontinuedProduct() {
        activeProduct.discontinue();
        when(managerAccount.hasRole(Role.of("MANAGER"))).thenReturn(true);
        when(userAccountManagement.findByUsername("manager"))
                .thenReturn(Optional.of(managerAccount));
        when(householdCatalog.findByProductCode("GD001"))
                .thenReturn(Optional.of(activeProduct));

        assertThatThrownBy(() -> inventoryService.importStock(
                "GD001", 5, new BigDecimal("200000"), "manager"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ngừng kinh doanh");

        verify(stockReceiptRepository, never()).save(any());
        verify(inventory, never()).save(any());
    }

    @Test
    void importStock_shouldRejectNonPositiveQuantity() {
        when(managerAccount.hasRole(Role.of("MANAGER"))).thenReturn(true);
        when(userAccountManagement.findByUsername("manager"))
                .thenReturn(Optional.of(managerAccount));
        when(householdCatalog.findByProductCode("GD001"))
                .thenReturn(Optional.of(activeProduct));

        assertThatThrownBy(() -> inventoryService.importStock(
                "GD001", 0, new BigDecimal("200000"), "manager"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("số nguyên dương");

        verify(stockReceiptRepository, never()).save(any());
        verify(inventory, never()).save(any());
    }

    @Test
    void importStock_shouldRejectNonPositiveImportPrice() {
        when(managerAccount.hasRole(Role.of("MANAGER"))).thenReturn(true);
        when(userAccountManagement.findByUsername("manager"))
                .thenReturn(Optional.of(managerAccount));
        when(householdCatalog.findByProductCode("GD001"))
                .thenReturn(Optional.of(activeProduct));

        assertThatThrownBy(() -> inventoryService.importStock(
                "GD001", 5, BigDecimal.ZERO, "manager"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("lớn hơn 0");

        verify(stockReceiptRepository, never()).save(any());
        verify(inventory, never()).save(any());
    }

    @Test
    void decreaseStock_shouldRejectWhenStockNotEnough() {
        UniqueInventoryItem existingItem = new UniqueInventoryItem(activeProduct, Quantity.of(3));
        when(inventory.findByProduct(activeProduct)).thenReturn(Optional.of(existingItem));

        assertThatThrownBy(() -> inventoryService.decreaseStock(activeProduct, 5))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("không đủ");

        assertThat(existingItem.getQuantity()).isEqualTo(Quantity.of(3));
        verify(inventory, never()).save(any());
    }
}