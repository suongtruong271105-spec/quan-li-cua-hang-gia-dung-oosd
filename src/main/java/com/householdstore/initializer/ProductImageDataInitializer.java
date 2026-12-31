package com.householdstore.initializer;

import java.util.UUID;

import org.salespointframework.core.DataInitializer;
import org.salespointframework.files.FileStorage;
import org.salespointframework.files.NamedBinary;

import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.householdstore.repository.HouseholdCatalog;

@Component
@Order(40)
public class ProductImageDataInitializer implements DataInitializer {

    private static final Logger LOG =
            LoggerFactory.getLogger(ProductImageDataInitializer.class);

    private final HouseholdCatalog householdCatalog;
    private final FileStorage fileStorage;

    public ProductImageDataInitializer(
            HouseholdCatalog householdCatalog,
            FileStorage fileStorage) {

        this.householdCatalog = householdCatalog;
        this.fileStorage = fileStorage;
    }

    @Override
    public void initialize() {

        householdCatalog.findAll().forEach(product -> {

            // Không ghi đè ảnh sản phẩm đã có
            if (product.getImage() != null
                    && !product.getImage().isBlank()) {
                return;
            }

            String productCode = product.getProductCode();

            // Tìm ảnh mẫu theo mã sản phẩm
            ClassPathResource resource = new ClassPathResource(
                    "static/images/products/"
                    + productCode + ".jpg"
            );

            if (!resource.exists()) {
                LOG.warn("Không tìm thấy ảnh: {}", productCode);
                return;
            }

            // Tạo tên ảnh duy nhất
            String fileName = UUID.randomUUID() + ".jpg";

            // Lưu ảnh bằng Salespoint FileStorage
            fileStorage.store(
                    NamedBinary.of(resource).withName(fileName)
            );

            // Gán tên ảnh cho sản phẩm
            product.setImage(fileName);

            householdCatalog.save(product);

            LOG.info("Đã gán ảnh cho sản phẩm: {}", productCode);
        });
    }
}