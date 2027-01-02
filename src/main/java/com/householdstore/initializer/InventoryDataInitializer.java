package com.householdstore.initializer;

import com.householdstore.repository.HouseholdCatalog;

import org.salespointframework.core.DataInitializer;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@Order(30)
public class InventoryDataInitializer implements DataInitializer {

    private static final Logger LOG =
            LoggerFactory.getLogger(InventoryDataInitializer.class);

    private final UniqueInventory<UniqueInventoryItem> inventory;

    private final HouseholdCatalog householdCatalog;

    public InventoryDataInitializer(
            UniqueInventory<UniqueInventoryItem> inventory,
            HouseholdCatalog householdCatalog) {

        this.inventory = inventory;
        this.householdCatalog = householdCatalog;
    }

    @Override
    public void initialize() {

        LOG.info("Initializing household inventory.");

        householdCatalog.findAll().forEach(product -> {

            // Không tạo lại nếu sản phẩm đã có tồn kho
            if (inventory.findByProduct(product).isEmpty()) {

                int quantity = getInitialQuantity(
                        product.getProductCode()
                );

                // Sử dụng Inventory và Quantity của Salespoint
                UniqueInventoryItem inventoryItem =
                        new UniqueInventoryItem(
                                product,
                                Quantity.of(quantity)
                        );

                inventory.save(inventoryItem);

                LOG.info(
                        "Created inventory for product: {}, quantity: {}",
                        product.getProductCode(),
                        quantity
                );
            }
        });

        LOG.info("Household inventory initialization completed.");
    }

    private int getInitialQuantity(String productCode) {

        return switch (productCode) {

            // 1. Đồ dùng nhà bếp
            case "GD001" -> 10;
            case "GD002" -> 5;
            case "GD003" -> 20;
            case "GD007" -> 25;
            case "GD008" -> 12;

            // 2. Đồ dùng sinh hoạt
            case "GD004" -> 15;
            case "GD005" -> 8;
            case "GD009" -> 18;
            case "GD010" -> 30;
            case "GD011" -> 10;

            // 3. Điện gia dụng
            case "GD012" -> 8;
            case "GD013" -> 12;
            case "GD014" -> 6;
            case "GD015" -> 5;
            case "GD016" -> 7;

            // 4. Đồ dùng bàn ăn
            case "GD017" -> 15;
            case "GD018" -> 25;
            case "GD019" -> 10;
            case "GD020" -> 30;
            case "GD021" -> 12;

            // 5. Dụng cụ vệ sinh
            case "GD022" -> 8;
            case "GD023" -> 20;
            case "GD024" -> 15;
            case "GD025" -> 30;
            case "GD026" -> 25;

            // 6. Đồ dùng lưu trữ
            case "GD027" -> 20;
            case "GD028" -> 15;
            case "GD029" -> 12;
            case "GD030" -> 6;
            case "GD031" -> 10;

            // 7. Đồ dùng phòng tắm
            case "GD032" -> 20;
            case "GD033" -> 8;
            case "GD034" -> 25;
            case "GD035" -> 30;
            case "GD036" -> 12;

            // 8. Đồ trang trí nhà cửa
            case "GD037" -> 8;
            case "GD038" -> 10;
            case "GD039" -> 5;
            case "GD040" -> 15;
            case "GD041" -> 12;

            // Sản phẩm được thêm thủ công
            default -> 0;
        };
    }
}