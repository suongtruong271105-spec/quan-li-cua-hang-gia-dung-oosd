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

        LOG.info("Initializing household products.");

        // ==========================================
        // 1. ĐỒ DÙNG NHÀ BẾP
        // ==========================================

        createProduct("GD001", "Nồi inox",
                350000, "Inox", "24 cm",
                "Sunhouse", "Đồ dùng nhà bếp");

        createProduct("GD002", "Chảo chống dính",
                250000, "Nhôm phủ chống dính", "28 cm",
                "Happy Cook", "Đồ dùng nhà bếp");

        createProduct("GD003", "Thớt gỗ",
                80000, "Gỗ", "30 x 20 cm",
                "Đức Thành", "Đồ dùng nhà bếp");

        createProduct("GD007", "Dao nhà bếp",
                125000, "Thép không gỉ", "20 cm",
                "Sunhouse", "Đồ dùng nhà bếp");

        createProduct("GD008", "Bộ vá sạn",
                180000, "Silicone", "6 món",
                "Elmich", "Đồ dùng nhà bếp");

        // ==========================================
        // 2. ĐỒ DÙNG SINH HOẠT
        // ==========================================

        createProduct("GD004", "Thau nhựa",
                45000, "Nhựa PP", "35 cm",
                "Duy Tân", "Đồ dùng sinh hoạt");

        createProduct("GD005", "Thùng rác nhựa",
                120000, "Nhựa PP", "15 lít",
                "Duy Tân", "Đồ dùng sinh hoạt");

        createProduct("GD009", "Xô nhựa",
                65000, "Nhựa PP", "12 lít",
                "Duy Tân", "Đồ dùng sinh hoạt");

        createProduct("GD010", "Bộ móc treo quần áo",
                55000, "Nhựa ABS", "10 chiếc",
                "Song Long", "Đồ dùng sinh hoạt");

        createProduct("GD011", "Ghế nhựa",
                95000, "Nhựa PP", "30 x 30 x 45 cm",
                "Duy Tân", "Đồ dùng sinh hoạt");

        // ==========================================
        // 3. ĐIỆN GIA DỤNG
        // ==========================================

        createProduct("GD012", "Nồi cơm điện",
                890000, "Nhựa ABS và hợp kim nhôm", "1.8 lít",
                "Sharp", "Điện gia dụng");

        createProduct("GD013", "Ấm siêu tốc",
                320000, "Inox", "1.7 lít",
                "Sunhouse", "Điện gia dụng");

        createProduct("GD014", "Máy xay sinh tố",
                750000, "Nhựa và thủy tinh", "1.5 lít",
                "Philips", "Điện gia dụng");

        createProduct("GD015", "Quạt điện đứng",
                690000, "Nhựa ABS và kim loại", "40 cm",
                "Senko", "Điện gia dụng");

        createProduct("GD016", "Bàn ủi hơi nước",
                580000, "Nhựa và hợp kim nhôm", "1200 W",
                "Panasonic", "Điện gia dụng");

        // ==========================================
        // 4. ĐỒ DÙNG BÀN ĂN
        // ==========================================

        createProduct("GD017", "Bộ chén sứ",
                240000, "Sứ", "6 chiếc",
                "Minh Long", "Đồ dùng bàn ăn");

        createProduct("GD018", "Đĩa sứ trắng",
                65000, "Sứ", "25 cm",
                "Minh Long", "Đồ dùng bàn ăn");

        createProduct("GD019", "Bộ ly thủy tinh",
                150000, "Thủy tinh", "6 ly x 300 ml",
                "Ocean", "Đồ dùng bàn ăn");

        createProduct("GD020", "Bộ đũa gỗ",
                85000, "Gỗ", "10 đôi",
                "Đức Thành", "Đồ dùng bàn ăn");

        createProduct("GD021", "Bộ muỗng nĩa inox",
                195000, "Inox 304", "12 món",
                "Elmich", "Đồ dùng bàn ăn");

        // ==========================================
        // 5. DỤNG CỤ VỆ SINH
        // ==========================================

        createProduct("GD022", "Cây lau nhà xoay",
                350000, "Inox và nhựa PP", "120 cm",
                "Lock&Lock", "Dụng cụ vệ sinh");

        createProduct("GD023", "Chổi quét nhà",
                65000, "Nhựa và sợi tổng hợp", "100 cm",
                "Scotch-Brite", "Dụng cụ vệ sinh");

        createProduct("GD024", "Ky hốt rác",
                45000, "Nhựa PP", "28 x 30 cm",
                "Duy Tân", "Dụng cụ vệ sinh");

        createProduct("GD025", "Bàn chải vệ sinh",
                35000, "Nhựa và sợi nylon", "18 cm",
                "Scotch-Brite", "Dụng cụ vệ sinh");

        createProduct("GD026", "Bộ khăn lau đa năng",
                75000, "Microfiber", "5 chiếc",
                "Scotch-Brite", "Dụng cụ vệ sinh");

        // ==========================================
        // 6. ĐỒ DÙNG LƯU TRỮ
        // ==========================================

        createProduct("GD027", "Hộp đựng thực phẩm",
                125000, "Nhựa PP", "1.2 lít",
                "Lock&Lock", "Đồ dùng lưu trữ");

        createProduct("GD028", "Hũ thủy tinh",
                85000, "Thủy tinh", "750 ml",
                "Luminarc", "Đồ dùng lưu trữ");

        createProduct("GD029", "Giỏ đựng đồ",
                110000, "Nhựa PP", "40 x 30 x 25 cm",
                "Duy Tân", "Đồ dùng lưu trữ");

        createProduct("GD030", "Kệ nhựa 3 tầng",
                285000, "Nhựa PP", "40 x 30 x 75 cm",
                "Song Long", "Đồ dùng lưu trữ");

        createProduct("GD031", "Bộ hộp đựng gia vị",
                165000, "Thủy tinh và nhựa", "6 hũ",
                "Lock&Lock", "Đồ dùng lưu trữ");

        // ==========================================
        // 7. ĐỒ DÙNG PHÒNG TẮM
        // ==========================================

        createProduct("GD032", "Khăn tắm cotton",
                135000, "Cotton", "70 x 140 cm",
                "Everon", "Đồ dùng phòng tắm");

        createProduct("GD033", "Kệ phòng tắm",
                195000, "Inox", "30 x 15 cm",
                "Inox 304", "Đồ dùng phòng tắm");

        createProduct("GD034", "Hộp đựng xà phòng",
                45000, "Nhựa ABS", "13 x 9 cm",
                "Duy Tân", "Đồ dùng phòng tắm");

        createProduct("GD035", "Cốc đánh răng",
                35000, "Nhựa PP", "350 ml",
                "Lock&Lock", "Đồ dùng phòng tắm");

        createProduct("GD036", "Thảm chống trượt",
                120000, "Cao su", "40 x 60 cm",
                "OEM", "Đồ dùng phòng tắm");

        // ==========================================
        // 8. ĐỒ TRANG TRÍ NHÀ CỬA
        // ==========================================

        createProduct("GD037", "Đồng hồ treo tường",
                250000, "Nhựa và kính", "30 cm",
                "Casio", "Đồ trang trí nhà cửa");

        createProduct("GD038", "Lọ hoa thủy tinh",
                180000, "Thủy tinh", "25 cm",
                "Luminarc", "Đồ trang trí nhà cửa");

        createProduct("GD039", "Đèn bàn trang trí",
                390000, "Kim loại và nhựa", "35 cm",
                "Rạng Đông", "Đồ trang trí nhà cửa");

        createProduct("GD040", "Khung ảnh để bàn",
                95000, "Gỗ và kính", "13 x 18 cm",
                "OEM", "Đồ trang trí nhà cửa");

        createProduct("GD041", "Chậu cây trang trí",
                145000, "Gốm", "15 cm",
                "OEM", "Đồ trang trí nhà cửa");

        LOG.info("Household product initialization completed.");
    }

    private void createProduct(
            String code,
            String name,
            long price,
            String material,
            String size,
            String brand,
            String category) {

        // Chỉ thêm sản phẩm nếu mã chưa tồn tại
        if (householdCatalog.existsByProductCode(code)) {
            return;
        }

        // Tạo sản phẩm mở rộng từ Salespoint Product
        HouseholdProduct product = new HouseholdProduct(
                code,
                name,
                Money.of(price, "VND"),
                material,
                size,
                brand
        );

        // Sử dụng cơ chế danh mục của Salespoint
        product.addCategory(category);

        // Lưu sản phẩm thông qua Catalog
        householdCatalog.save(product);

        LOG.info("Created product: {} - {}", code, name);
    }
}