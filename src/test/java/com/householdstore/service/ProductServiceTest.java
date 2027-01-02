package com.householdstore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.dto.ProductForm;
import com.householdstore.repository.HouseholdCatalog;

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
import org.springframework.data.util.Streamable;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private HouseholdCatalog householdCatalog;

    @Mock
    private UniqueInventory<UniqueInventoryItem> inventory;

    @Mock
    private ProductImageService productImageService;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(
                householdCatalog, inventory, productImageService);
    }

    // Du lieu mau cua form them/cap nhat san pham.
    private ProductForm validForm(String code) {
        ProductForm form = new ProductForm();
        form.setProductCode(code);
        form.setName("Nồi inox");
        form.setPrice(new BigDecimal("350000"));
        form.setCategory("Đồ dùng nhà bếp");
        form.setMaterial("Inox");
        form.setSize("24 cm");
        form.setBrand("Sunhouse");
        return form;
    }

    private HouseholdProduct product(String code, String name, String category) {
        HouseholdProduct product = new HouseholdProduct(
                code, name, Money.of(350000, "VND"),
                "Inox", "24 cm", "Sunhouse");
        product.addCategory(category);
        return product;
    }

    // UC-03: Xem danh sach.
    @Test
    void findAll_shouldReturnCatalogProducts() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        when(householdCatalog.findAll()).thenReturn(Streamable.of(p));

        assertThat(productService.findAll().toList()).containsExactly(p);
    }

    // UC-04: Tim theo ten hoac ma.
    @Test
    void search_shouldUseTrimmedKeyword() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        when(householdCatalog
                .findByNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(
                        "GD001", "GD001"))
                .thenReturn(Streamable.of(p));

        assertThat(productService.search(" GD001 ", "").toList())
                .containsExactly(p);
    }

    @Test
    void search_shouldReturnEmptyWhenNoMatch() {
        when(householdCatalog
                .findByNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(
                        "XYZ", "XYZ"))
                .thenReturn(Streamable.empty());

        assertThat(productService.search("XYZ", "").toList()).isEmpty();
    }

    @Test
    void search_shouldFilterByCategory() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        when(householdCatalog.findByCategory("Nhà bếp"))
                .thenReturn(Streamable.of(p));

        assertThat(productService.search("", "Nhà bếp").toList())
                .containsExactly(p);
    }

    @Test
    void search_shouldCombineKeywordAndCategory() {
        var p1 = product("GD001", "Nồi inox", "Nhà bếp");
        var p2 = product("GD002", "Chảo", "Nhà bếp");
        when(householdCatalog.findByCategory("Nhà bếp"))
                .thenReturn(Streamable.of(p1, p2));

        assertThat(productService.search("INOX", "Nhà bếp").toList())
                .containsExactly(p1);
    }

    // UC-05: Xem chi tiet.
    @Test
    void findById_shouldReturnProduct() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        when(householdCatalog.findById(p.getId())).thenReturn(Optional.of(p));

        assertThat(productService.findById(p.getId())).contains(p);
    }

    // UC-06: Them san pham va khoi tao ton kho.
    @Test
    void createProduct_shouldNormalizeCodeAndCreateZeroStock() {
        ProductForm form = validForm(" gd099 ");
        when(householdCatalog.save(any(HouseholdProduct.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HouseholdProduct saved = productService.createProduct(form);

        assertThat(saved.getProductCode()).isEqualTo("GD099");
        assertThat(saved.getName()).isEqualTo("Nồi inox");
        assertThat(saved.getPrice()).isEqualTo(Money.of(350000, "VND"));
        assertThat(saved.getMaterial()).isEqualTo("Inox");
        assertThat(saved.getSize()).isEqualTo("24 cm");
        assertThat(saved.getBrand()).isEqualTo("Sunhouse");
        assertThat(saved.getCategories().stream().toList())
                .containsExactly("Đồ dùng nhà bếp");
        assertThat(saved.isActive()).isTrue();

        ArgumentCaptor<UniqueInventoryItem> captor =
                ArgumentCaptor.forClass(UniqueInventoryItem.class);
        verify(inventory).save(captor.capture());
        assertThat(captor.getValue().getQuantity()).isEqualTo(Quantity.of(0));
        assertThat(captor.getValue().getProduct()).isEqualTo(saved);
        verify(householdCatalog).save(saved);
        verifyNoInteractions(productImageService);
    }

    @Test
    void createProduct_shouldRejectDuplicateCode() {
        ProductForm form = validForm(" gd001 ");
        when(householdCatalog.existsByProductCode("GD001")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(form))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Mã sản phẩm đã tồn tại");

        verify(householdCatalog, never()).save(any());
        verifyNoInteractions(inventory, productImageService);
    }

    @Test
    void createProduct_shouldStoreImageWhenProvided() {
        ProductForm form = validForm("GD099");
        // File gia lap: chi kiem tra ProductService goi dich vu luu anh.
        MockMultipartFile file = new MockMultipartFile(
                "imageFile", "product.jpg", "image/jpeg", new byte[] { 1, 2 });
        form.setImageFile(file);

        when(productImageService.storeImage(file)).thenReturn("saved.jpg");
        when(householdCatalog.save(any(HouseholdProduct.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(productService.createProduct(form).getImage())
                .isEqualTo("saved.jpg");
        verify(productImageService).storeImage(file);
    }

    // UC-07: Cap nhat.
    @Test
    void updateProduct_shouldUpdateFieldsAndKeepExistingImage() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        p.setImage("old.jpg");
        ProductForm form = validForm("GD001");
        form.setName("Nồi inox cao cấp");
        form.setPrice(new BigDecimal("400000"));
        form.setCategory("Đồ dùng sinh hoạt");

        when(householdCatalog.findById(p.getId())).thenReturn(Optional.of(p));
        when(householdCatalog.save(p)).thenReturn(p);

        var updated = productService.updateProduct(p.getId(), form);

        assertThat(updated.getName()).isEqualTo("Nồi inox cao cấp");
        assertThat(updated.getPrice()).isEqualTo(Money.of(400000, "VND"));
        assertThat(updated.getCategories().stream().toList())
                .containsExactly("Đồ dùng sinh hoạt");
        assertThat(updated.getImage()).isEqualTo("old.jpg");
        verify(householdCatalog).save(p);
        verifyNoInteractions(inventory, productImageService);
    }

    @Test
    void updateProduct_shouldRejectChangingCode() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        when(householdCatalog.findById(p.getId())).thenReturn(Optional.of(p));

        assertThatThrownBy(() ->
                productService.updateProduct(p.getId(), validForm("GD999")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Không được thay đổi mã sản phẩm");

        verify(householdCatalog, never()).save(any());
    }

    // UC-08: Ngung kinh doanh.
    @Test
    void discontinueProduct_shouldSetInactiveAndSave() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        when(householdCatalog.findById(p.getId())).thenReturn(Optional.of(p));

        productService.discontinueProduct(p.getId());

        assertThat(p.isActive()).isFalse();
        verify(householdCatalog).save(p);
        verifyNoInteractions(inventory);
    }

    @Test
    void discontinueProduct_shouldRejectAlreadyInactiveProduct() {
        var p = product("GD001", "Nồi inox", "Nhà bếp");
        p.discontinue();
        when(householdCatalog.findById(p.getId())).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> productService.discontinueProduct(p.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã ngừng kinh doanh");

        verify(householdCatalog, never()).save(any());
    }

    // UC-21: Goi y toi da bon san pham cung nhom, sap xep theo ma.
    @Test
    void findRelatedProducts_shouldExcludeCurrentAndInactiveAndLimitToFour() {
        String category = "Nhà bếp";
        var current = product("GD010", "Nồi", category);
        var p1 = product("GD001", "Chảo", category);
        var p2 = product("GD002", "Thớt", category);
        var p3 = product("GD003", "Muỗng", category);
        var p4 = product("GD004", "Đĩa", category);
        var p5 = product("GD005", "Bát", category);
        var inactive = product("GD000", "Nồi cũ", category);
        inactive.discontinue();

        when(householdCatalog.findById(current.getId()))
                .thenReturn(Optional.of(current));
        when(householdCatalog.findByCategory(category))
                .thenReturn(Streamable.of(p5, current, p3, inactive, p1, p4, p2, p1));

        assertThat(productService.findRelatedProducts(current.getId()))
                .extracting(HouseholdProduct::getProductCode)
                .containsExactly("GD001", "GD002", "GD003", "GD004");
    }

    @Test
    void findAllCategories_shouldRemoveDuplicatesAndSort() {
        var p1 = product("GD001", "Nồi", "Nhà bếp");
        var p2 = product("GD002", "Chảo", "Nhà bếp");
        var p3 = product("GD003", "Thau", "Sinh hoạt");
        when(householdCatalog.findAll()).thenReturn(Streamable.of(p3, p1, p2));

        assertThat(productService.findAllCategories())
                .containsExactly("Nhà bếp", "Sinh hoạt");
    }
}
