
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

        householdCatalog.findAll().forEach(product -> {

            if (inventory.findByProduct(product).isEmpty()) {

                int quantity = getInitialQuantity(
                    product.getProductCode()
                );

                inventory.save(
                    new UniqueInventoryItem(
                        product,
                        Quantity.of(quantity)
                    )
                );

                LOG.info(
                    "Created inventory for product: {}",
                    product.getProductCode()
                );
            }
        });
    }

    private int getInitialQuantity(String productCode) {

        return switch (productCode) {
            case "GD001" -> 10;
            case "GD002" -> 5;
            case "GD003" -> 20;
            case "GD004" -> 15;
            case "GD005" -> 8;
            default -> 0;
        };
    }
}
