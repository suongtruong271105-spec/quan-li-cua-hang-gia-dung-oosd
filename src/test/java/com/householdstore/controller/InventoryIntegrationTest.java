package com.householdstore.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.domain.StockReceipt;
import com.householdstore.repository.HouseholdCatalog;
import com.householdstore.service.InventoryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:inventory-test;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class InventoryIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private HouseholdCatalog householdCatalog;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void staffCanViewInventoryButCannotImportOrViewReceipts() throws Exception {
        mockMvc.perform(get("/inventory").with(user("staff").roles("STAFF")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/manager/inventory/import").with(user("staff").roles("STAFF")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/manager/inventory/receipts").with(user("staff").roles("STAFF")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/inventory/import")
                        .with(user("staff").roles("STAFF"))
                        .with(csrf())
                        .param("productCode", "GD001")
                        .param("quantity", "5")
                        .param("importPrice", "200000"))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCanImportStockMultipleTimesWithDifferentImportPrices() throws Exception {
        HouseholdProduct product = householdCatalog.findByProductCode("GD001").orElseThrow();
        int stockBefore = inventoryService.getStockQuantity(product);
        var sellingPriceBefore = product.getPrice();

        // Lần nhập 1: 4 cái giá 200.000
        mockMvc.perform(post("/manager/inventory/import")
                        .with(user("manager").roles("MANAGER"))
                        .with(csrf())
                        .param("productCode", "GD001")
                        .param("quantity", "4")
                        .param("importPrice", "200000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inventory"));

        // Lần nhập 2: 6 cái giá 215.000
        mockMvc.perform(post("/manager/inventory/import")
                        .with(user("manager").roles("MANAGER"))
                        .with(csrf())
                        .param("productCode", "GD001")
                        .param("quantity", "6")
                        .param("importPrice", "215000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inventory"));

        // Kiểm tra tồn kho tăng đúng +10, giá bán giữ nguyên, 2 phiếu nhập giữ nguyên đơn giá riêng
        HouseholdProduct reloaded = householdCatalog.findByProductCode("GD001").orElseThrow();
        assertThat(inventoryService.getStockQuantity(reloaded)).isEqualTo(stockBefore + 10);
        assertThat(reloaded.getPrice()).isEqualTo(sellingPriceBefore);

        List<StockReceipt> receipts = inventoryService.getStockReceipts("GD001");
        assertThat(receipts).hasSizeGreaterThanOrEqualTo(2);
        assertThat(receipts).extracting(r -> r.getImportPrice().longValue())
                .contains(200000L, 215000L);
    }
}