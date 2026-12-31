
package com.householdstore.repository;

import java.util.Optional;

import org.salespointframework.catalog.Catalog;
import org.springframework.data.util.Streamable;

import com.householdstore.domain.HouseholdProduct;

public interface HouseholdCatalog
        extends Catalog<HouseholdProduct> {

    // Tìm sản phẩm theo mã chính xác
    Optional<HouseholdProduct> findByProductCode(
            String productCode);

    // Kiểm tra mã sản phẩm đã tồn tại
    boolean existsByProductCode(String productCode);

    // Tìm kiếm theo tên
    Streamable<HouseholdProduct>
        findByNameContainingIgnoreCase(String name);

    // Tìm kiếm theo mã sản phẩm
    Streamable<HouseholdProduct>
        findByProductCodeContainingIgnoreCase(
                String productCode);

    // Tìm kiếm theo tên hoặc mã sản phẩm
    Streamable<HouseholdProduct>
        findByNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(
                String name,
                String productCode);

    // Lọc sản phẩm theo trạng thái
    Streamable<HouseholdProduct> findByActive(
            boolean active);
}
