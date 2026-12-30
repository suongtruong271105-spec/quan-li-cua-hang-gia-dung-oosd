
package com.householdstore.controller;

import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InventoryController {

    private final UniqueInventory<UniqueInventoryItem> inventory;

    public InventoryController(
            UniqueInventory<UniqueInventoryItem> inventory) {

        this.inventory = inventory;
    }

    @GetMapping("/inventory")
    public String listInventory(Model model) {

        model.addAttribute(
            "inventoryItems",
            inventory.findAll()
        );

        return "inventory/list";
    }
}
