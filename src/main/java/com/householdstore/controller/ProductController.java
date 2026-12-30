
package com.householdstore.controller;

import com.householdstore.repository.HouseholdCatalog;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProductController {

    private final HouseholdCatalog householdCatalog;

    public ProductController(HouseholdCatalog householdCatalog) {
        this.householdCatalog = householdCatalog;
    }

    @GetMapping("/products")
    public String listProducts(Model model) {

        model.addAttribute(
            "products",
            householdCatalog.findAll()
        );

        return "products/list";
    }
}
