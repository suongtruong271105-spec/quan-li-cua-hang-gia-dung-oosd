package com.householdstore.repository;

import java.util.List;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.domain.StockReceipt;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository quản lý dữ liệu lịch sử phiếu nhập hàng.
 */
public interface StockReceiptRepository extends JpaRepository<StockReceipt, Long> {

    List<StockReceipt> findAllByOrderByImportDateDescIdDesc();

    List<StockReceipt> findByProductOrderByImportDateDescIdDesc(HouseholdProduct product);

    boolean existsByReceiptCode(String receiptCode);
}