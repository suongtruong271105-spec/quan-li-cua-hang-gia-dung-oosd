
package com.householdstore.initializer;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.repository.HouseholdCatalog;

import org.javamoney.moneta.Money;
import org.salespointframework.core.DataInitializer;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@Order(20)
public class ProductDataInitializer implements DataInitializer {

    private static final Logger LOG =
            LoggerFactory.getLogger(ProductDataInitializer.class);

    private final HouseholdCatalog householdCatalog;

    public ProductDataInitializer(
            HouseholdCatalog householdCatalog) {

        this.householdCatalog = householdCatalog;
    }

    @Override
    public void initialize() {

        if (householdCatalog.findAll().iterator().hasNext()) {
            return;
        }

        LOG.info("Creating default household products.");

        createProduct(
            "GD001",
            "Nồi inox",
            350000,
            "Inox",
            "24 cm",
            "Sunhouse",
            "Đồ dùng nhà bếp"
        );

        createProduct(
            "GD002",
            "Chảo chống dính",
            250000,
            "Nhôm phủ chống dính",
            "28 cm",
            "Happy Cook",
            "Đồ dùng nhà bếp"
        );

        createProduct(
            "GD003",
            "Thớt gỗ",
            80000,
            "Gỗ",
            "30 x 20 cm",
            "Đức Thành",
            "Đồ dùng nhà bếp"
        );

        createProduct(
            "GD004",
            "Thau nhựa",
            45000,
            "Nhựa PP",
            "35 cm",
            "Duy Tân",
            "Đồ dùng sinh hoạt"
        );

        createProduct(
            "GD005",
            "Thùng rác nhựa",
            120000,
            "Nhựa PP",
            "15 lít",
            "Duy Tân",
            "Đồ dùng sinh hoạt"
        );

        LOG.info("Default household products created.");
    }

    private void createProduct(
            String code,
            String name,
            long price,
            String material,
            String size,
            String brand,
            String category) {

        HouseholdProduct product = new HouseholdProduct(
            code,
            name,
            Money.of(price, "VND"),
            material,
            size,
            brand
        );

        product.addCategory(category);

        householdCatalog.save(product);
    }
}
