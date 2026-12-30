
package com.householdstore.repository;

import java.util.Optional;

import com.householdstore.domain.HouseholdProduct;

import org.salespointframework.catalog.Catalog;
import org.springframework.data.util.Streamable;

public interface HouseholdCatalog
        extends Catalog<HouseholdProduct> {

    // Tìm sản phẩm theo mã
    Optional<HouseholdProduct> findByProductCode(
            String productCode);

    // Kiểm tra mã sản phẩm đã tồn tại
    boolean existsByProductCode(String productCode);

    // Tìm kiếm theo tên sản phẩm
    Streamable<HouseholdProduct>
        findByNameContainingIgnoreCase(String name);

    // Tìm kiếm theo mã sản phẩm
    Streamable<HouseholdProduct>
        findByProductCodeContainingIgnoreCase(String productCode);

    // Danh sách sản phẩm theo trạng thái
    Streamable<HouseholdProduct> findByActive(boolean active);

}
