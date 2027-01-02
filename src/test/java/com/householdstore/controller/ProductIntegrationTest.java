package com.householdstore.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import javax.imageio.ImageIO;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.repository.HouseholdCatalog;
import com.householdstore.service.InventoryService;

import org.javamoney.moneta.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:product-integration-test;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "salespoint.storage.location=./target/test-uploads/product-integration"
})
class ProductIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private HouseholdCatalog householdCatalog;

    @Autowired
    private InventoryService inventoryService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private AbstractMockHttpServletRequestBuilder<?> form(
            AbstractMockHttpServletRequestBuilder<?> request,
            String code, String name, String price) {

        return request
                .with(user("manager").roles("MANAGER"))
                .with(csrf())
                .param("productCode", code)
                .param("name", name)
                .param("price", price)
                .param("category", "Nhóm kiểm thử")
                .param("material", "Inox")
                .param("size", "24 cm")
                .param("brand", "Sunhouse");
    }

    // UC-03, UC-05: nhan vien duoc xem san pham.
    @Test
    void staffCanViewProductListAndDetail() throws Exception {
        HouseholdProduct product = householdCatalog
                .findByProductCode("GD001").orElseThrow();

        mockMvc.perform(get("/products")
                        .with(user("staff").roles("STAFF")))
                .andExpect(status().isOk())
                .andExpect(view().name("products/list"))
                .andExpect(model().attributeExists("products", "categories"));

        mockMvc.perform(get("/products/{id}", product.getId())
                        .with(user("staff").roles("STAFF")))
                .andExpect(status().isOk())
                .andExpect(view().name("products/detail"))
                .andExpect(model().attributeExists("product", "relatedProducts"));
    }

    // FR-02: chan yeu cau cua nhan vien tai phia may chu.
    @Test
    void staffCannotCreateUpdateOrDiscontinueProducts() throws Exception {
        HouseholdProduct p = householdCatalog
                .findByProductCode("GD001").orElseThrow();

        mockMvc.perform(get("/manager/products/create")
                        .with(user("staff").roles("STAFF")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/products/create")
                        .with(user("staff").roles("STAFF")).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/manager/products/{id}/edit", p.getId())
                        .with(user("staff").roles("STAFF")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/products/{id}/edit", p.getId())
                        .with(user("staff").roles("STAFF")).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/products/{id}/discontinue", p.getId())
                        .with(user("staff").roles("STAFF")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    // UC-06, UC-07, UC-08: kiem tra quy trinh va du lieu H2.
    @Test
    void managerCanCreateUpdateAndDiscontinueProduct() throws Exception {

        String code = "IT-PROD-01";

        mockMvc.perform(get("/manager/products/create")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(view().name("products/create"));

        mockMvc.perform(form(post("/manager/products/create"),
                        code, "Nồi kiểm thử", "350000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));

        HouseholdProduct created = householdCatalog
                .findByProductCode(code).orElseThrow();
        assertThat(created.isActive()).isTrue();
        assertThat(created.getPrice()).isEqualTo(Money.of(350000, "VND"));
        assertThat(inventoryService.getStockQuantity(created)).isZero();

        mockMvc.perform(get("/manager/products/{id}/edit", created.getId())
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(view().name("products/edit"));

        mockMvc.perform(form(
                        post("/manager/products/{id}/edit", created.getId()),
                        code, "Nồi đã cập nhật", "400000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));

        HouseholdProduct updated = householdCatalog
                .findByProductCode(code).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Nồi đã cập nhật");
        assertThat(updated.getPrice()).isEqualTo(Money.of(400000, "VND"));

        mockMvc.perform(post("/manager/products/{id}/discontinue", updated.getId())
                        .with(user("manager").roles("MANAGER")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));

        HouseholdProduct discontinued = householdCatalog
                .findByProductCode(code).orElseThrow();
        assertThat(discontinued.isActive()).isFalse();
        assertThat(inventoryService.getStockQuantity(discontinued)).isZero();
    }

    @Test
    void createShouldRejectDuplicateProductCode() throws Exception {
        HouseholdProduct original = householdCatalog
                .findByProductCode("GD001").orElseThrow();

        mockMvc.perform(form(post("/manager/products/create"),
                        " gd001 ", "Sản phẩm trùng mã", "100000"))
                .andExpect(status().isOk())
                .andExpect(view().name("products/create"))
                .andExpect(model().attributeHasFieldErrors(
                        "productForm", "productCode"));

        HouseholdProduct reloaded = householdCatalog
                .findByProductCode("GD001").orElseThrow();
        assertThat(reloaded.getId()).isEqualTo(original.getId());
        assertThat(reloaded.getName()).isEqualTo(original.getName());
        assertThat(reloaded.getPrice()).isEqualTo(original.getPrice());
    }

    // Kiem tra Bean Validation qua Controller that.
    @Test
    void createShouldRejectInvalidSellingPrice() throws Exception {
        for (String price : List.of("0", "-1", "1.5")) {
            mockMvc.perform(form(post("/manager/products/create"),
                            "IT-PROD-02", "Nồi kiểm thử", price))
                    .andExpect(status().isOk())
                    .andExpect(view().name("products/create"))
                    .andExpect(model().attributeHasFieldErrors(
                            "productForm", "price"));
        }

        assertThat(householdCatalog.findByProductCode("IT-PROD-02"))
                .isEmpty();
    }

    // UC-04: truy van Catalog that.
    @Test
    void searchAndFilterShouldReturnMatchingProducts() throws Exception {
        HouseholdProduct p = householdCatalog
                .findByProductCode("GD001").orElseThrow();
        String category = p.getCategories().stream().findFirst().orElseThrow();

        var result = mockMvc.perform(get("/products")
                        .with(user("staff").roles("STAFF"))
                        .param("keyword", "GD001")
                        .param("category", category))
                .andExpect(status().isOk())
                .andExpect(view().name("products/list"))
                .andReturn();

        Object products = result.getModelAndView().getModel().get("products");
        assertThat(products).isInstanceOf(List.class);
        List<?> list = (List<?>) products;
        assertThat(list).hasSize(1);
        assertThat(((HouseholdProduct) list.getFirst()).getId())
                .isEqualTo(p.getId());
    }

    // Tao tep PNG that va kiem tra luu/truy xuat qua FileStorage.
    @Test
    void createShouldStoreAndServeValidPngImage() throws Exception {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        assertThat(ImageIO.write(image, "png", bytes)).isTrue();

        MockMultipartFile file = new MockMultipartFile(
                "imageFile", "product.png", "image/png", bytes.toByteArray());

        mockMvc.perform(form(multipart("/manager/products/create").file(file),
                        "IT-PROD-03", "Nồi có ảnh", "350000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));

        var saved = householdCatalog.findByProductCode("IT-PROD-03").orElseThrow();
        assertThat(saved.getImage()).endsWith(".png");

        mockMvc.perform(get("/product-images/{fileName}", saved.getImage())
                        .with(user("staff").roles("STAFF")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(bytes.toByteArray()));
    }

    // Khong chap nhan tep van ban gia danh JPG.
    @Test
    void createShouldRejectInvalidImageContent() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "imageFile", "fake.jpg", "image/jpeg",
                "Not an image".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        mockMvc.perform(form(multipart("/manager/products/create").file(file),
                        "IT-PROD-04", "Nồi ảnh lỗi", "350000"))
                .andExpect(status().isOk())
                .andExpect(view().name("products/create"))
                .andExpect(model().attributeHasErrors("productForm"));

        assertThat(householdCatalog.findByProductCode("IT-PROD-04"))
                .isEmpty();
    }
}
