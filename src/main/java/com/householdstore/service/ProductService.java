
package com.householdstore.service;

import java.util.Locale;
import java.util.Optional;

import org.javamoney.moneta.Money;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.data.util.Streamable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.dto.ProductForm;
import com.householdstore.repository.HouseholdCatalog;
import java.util.List;
import java.util.Comparator;
@Service
@Validated
@Transactional(readOnly = true)
public class ProductService {

    private final HouseholdCatalog householdCatalog;

    private final UniqueInventory<UniqueInventoryItem> inventory;
    private final ProductImageService productImageService;
    public ProductService(
            HouseholdCatalog householdCatalog,
            UniqueInventory<UniqueInventoryItem> inventory,
            ProductImageService productImageService) {

        this.householdCatalog = householdCatalog;
        this.inventory = inventory;
        this.productImageService = productImageService;
    }

    // UC-03: Xem danh sách sản phẩm
    public Streamable<HouseholdProduct> findAll() {
        return householdCatalog.findAll();
    }

    
 // UC-04: Tìm kiếm kết hợp lọc theo danh mục
  // UC-04: Tìm kiếm và lọc sản phẩm theo danh mục
public Streamable<HouseholdProduct> search(
        String keyword,
        String category) {

    boolean hasKeyword =
            keyword != null && !keyword.isBlank();

    boolean hasCategory =
            category != null && !category.isBlank();

    // Trường hợp 1: Không tìm kiếm, không lọc
    if (!hasKeyword && !hasCategory) {
        return householdCatalog.findAll();
    }

    // Trường hợp 2: Chỉ tìm kiếm theo tên hoặc mã
    if (!hasCategory) {

        String value = keyword.trim();

        return householdCatalog
                .findByNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(
                        value, value);
    }

    // Trường hợp 3: Lọc theo danh mục bằng Salespoint
    Streamable<HouseholdProduct> products =
            householdCatalog.findByCategory(category.trim());

    if (!hasKeyword) {
        return products;
    }

    // Trường hợp 4: Kết hợp tìm kiếm và lọc
    String value = keyword.trim()
            .toLowerCase(Locale.ROOT);

    return products.filter(product ->
            product.getName()
                    .toLowerCase(Locale.ROOT)
                    .contains(value)
            ||
            product.getProductCode()
                    .toLowerCase(Locale.ROOT)
                    .contains(value)
    );
}
// UC-05: Xem chi tiết sản phẩm
    public Optional<HouseholdProduct> findById(
            ProductIdentifier id) {

        return householdCatalog.findById(id);
    }

    // Danh sách sản phẩm đang kinh doanh
    public Streamable<HouseholdProduct> findActiveProducts() {
        return householdCatalog.findByActive(true);
    }

    // Kiểm tra mã sản phẩm
    public boolean existsByProductCode(String productCode) {

        String code = productCode.trim()
                .toUpperCase(Locale.ROOT);

        return householdCatalog.existsByProductCode(code);
    }

    // UC-06: Thêm sản phẩm
    @Transactional
    public HouseholdProduct createProduct(
            @Valid ProductForm form) {

        // 1. Chuẩn hóa mã sản phẩm
        String code = form.getProductCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        // 2. Kiểm tra trùng mã
        if (householdCatalog.existsByProductCode(code)) {
            throw new IllegalArgumentException(
                    "Mã sản phẩm đã tồn tại");
        }

        // 3. Tạo đối tượng sản phẩm
        HouseholdProduct product = new HouseholdProduct(
                code,
                form.getName().trim(),
                Money.of(form.getPrice(), "VND"),
                form.getMaterial().trim(),
                form.getSize().trim(),
                form.getBrand().trim()
        );

        // 4. Thêm nhóm sản phẩm
        product.addCategory(form.getCategory().trim());
     // Lưu hình ảnh nếu quản lý có tải lên
        if (form.getImageFile() != null
                && !form.getImageFile().isEmpty()) {

            String imageName = productImageService.storeImage(
                    form.getImageFile());

            product.setImage(imageName);
        }
        // 5. Lưu sản phẩm vào Catalog
        HouseholdProduct savedProduct =
                householdCatalog.save(product);

        // 6. Khởi tạo tồn kho bằng 0
        UniqueInventoryItem inventoryItem =
                new UniqueInventoryItem(
                        savedProduct,
                        Quantity.of(0)
                );

        inventory.save(inventoryItem);

        // 7. Trả về sản phẩm vừa tạo
        return savedProduct;
    }

    public ProductForm getProductForm(ProductIdentifier id) {

        HouseholdProduct product = householdCatalog.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Sản phẩm không tồn tại"));

        ProductForm form = new ProductForm();

        form.setProductCode(product.getProductCode());
        form.setName(product.getName());

        form.setPrice(product.getPrice().getNumber()
                .numberValueExact(java.math.BigDecimal.class));

        form.setMaterial(product.getMaterial());
        form.setSize(product.getSize());
        form.setBrand(product.getBrand());

        form.setCategory(product.getCategories()
                .stream()
                .findFirst()
                .orElse(""));

        return form;
    }
    
 // UC-07: Cập nhật sản phẩm
    @Transactional
    public HouseholdProduct updateProduct(
            ProductIdentifier id,
            @Valid ProductForm form) {

        HouseholdProduct product = householdCatalog.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Sản phẩm không tồn tại"));

        // Không cho phép thay đổi mã sản phẩm
        if (!product.getProductCode().equals(form.getProductCode())) {
            throw new IllegalArgumentException(
                    "Không được thay đổi mã sản phẩm");
        }

        // Cập nhật thông tin
        product.setName(form.getName().trim());

        product.setPrice(
                Money.of(form.getPrice(), "VND"));

        product.setMaterial(form.getMaterial().trim());

        product.setSize(form.getSize().trim());

        product.setBrand(form.getBrand().trim());

        // Xóa nhóm sản phẩm cũ
        var oldCategories = product.getCategories()
                .stream()
                .toList();

        for (String category : oldCategories) {
            product.removeCategory(category);
        }

        // Thêm nhóm sản phẩm mới
        product.addCategory(form.getCategory().trim());

     // Chỉ thay đổi ảnh nếu có ảnh mới
     if (form.getImageFile() != null
             && !form.getImageFile().isEmpty()) {

         String imageName = productImageService.storeImage(
                 form.getImageFile());

         product.setImage(imageName);
     }
        return householdCatalog.save(product);
    }

 // UC-08: Ngừng kinh doanh sản phẩm
 @Transactional
 public void discontinueProduct(ProductIdentifier id) {

     // 1. Tìm sản phẩm
     HouseholdProduct product = householdCatalog.findById(id)
             .orElseThrow(() -> new IllegalArgumentException(
                     "Sản phẩm không tồn tại"));

     // 2. Kiểm tra trạng thái hiện tại
     if (!product.isActive()) {
         throw new IllegalArgumentException(
                 "Sản phẩm đã ngừng kinh doanh");
     }

     // 3. Thay đổi trạng thái
     product.discontinue();

     // 4. Lưu thay đổi
     householdCatalog.save(product);
 }
//UC-21: Gợi ý sản phẩm cùng nhóm
// UC-21: Gợi ý sản phẩm cùng nhóm
public List<HouseholdProduct> findRelatedProducts(
        ProductIdentifier id) {

    // Tìm sản phẩm đang xem
    HouseholdProduct currentProduct = householdCatalog.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                    "Sản phẩm không tồn tại"));

    // Lấy danh mục từ Salespoint Product
    var categories = currentProduct.getCategories()
            .stream()
            .toList();

    if (categories.isEmpty()) {
        return List.of();
    }

    // Tận dụng Catalog để tìm sản phẩm cùng nhóm
    return categories.stream()
            .flatMap(category ->
                    householdCatalog.findByCategory(category)
                            .stream())

            // Loại bỏ sản phẩm trùng lặp
            .distinct()

            // Chỉ lấy sản phẩm đang kinh doanh
            .filter(HouseholdProduct::isActive)

            // Loại bỏ sản phẩm đang xem
            .filter(product ->
                    !product.getId().equals(id))

            // Sắp xếp theo mã sản phẩm
            .sorted(Comparator.comparing(
                    HouseholdProduct::getProductCode))

            // Tối đa 4 sản phẩm
            .limit(4)

            .toList();
}
//Lấy danh sách danh mục hiện có trong Catalog
public List<String> findAllCategories() {

 return householdCatalog.findAll()
         .stream()

         // Lấy danh mục của từng sản phẩm
         .flatMap(product ->
                 product.getCategories().stream())

         // Loại bỏ danh mục rỗng
         .filter(category -> !category.isBlank())

         // Loại bỏ danh mục trùng lặp
         .distinct()

         // Sắp xếp theo tên
         .sorted(String.CASE_INSENSITIVE_ORDER)

         .toList();
}
}
