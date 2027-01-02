
package com.householdstore.controller;

import java.util.List;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.householdstore.service.ProductService;
import jakarta.validation.Valid;

import com.householdstore.domain.HouseholdProduct;
import com.householdstore.dto.ProductForm;
@Controller
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    
   // UC-03, UC-04: Xem danh sách, tìm kiếm và lọc sản phẩm
@GetMapping("/products")
public String listProducts(

        @RequestParam(defaultValue = "")
        String keyword,

        @RequestParam(defaultValue = "")
        String category,

        Model model) {

    var products = productService
            .search(keyword, category)
            .toList();

    model.addAttribute("products", products);

    model.addAttribute("keyword", keyword);

    model.addAttribute("category", category);

    

    model.addAttribute("totalProducts",
            products.size());

    return "products/list";
}
   // UC-05: Xem chi tiết sản phẩm
// UC-21: Gợi ý sản phẩm cùng nhóm
@GetMapping("/products/{id}")
public String detail(
        @PathVariable("id") ProductIdentifier id,
        Model model) {

    HouseholdProduct product = productService.findById(id)
    		
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Sản phẩm không tồn tại"));

    model.addAttribute("product", product);

    model.addAttribute("relatedProducts",
            productService.findRelatedProducts(id));

    return "products/detail";
}

 // UC-06: Hiển thị biểu mẫu thêm sản phẩm
 @GetMapping("/manager/products/create")
 public String showCreateForm(Model model) {

     model.addAttribute("productForm", new ProductForm());

     return "products/create";
 }

 // UC-06: Xử lý thêm sản phẩm
 @PostMapping("/manager/products/create")
 public String createProduct(
         @Valid @ModelAttribute("productForm")
         ProductForm productForm,
         BindingResult bindingResult,
         RedirectAttributes redirectAttributes) {

     // Kiểm tra dữ liệu đầu vào
     if (bindingResult.hasErrors()) {
         return "products/create";
     }

     // Kiểm tra trùng mã sản phẩm
     if (productService.existsByProductCode(
             productForm.getProductCode())) {

         bindingResult.rejectValue(
                 "productCode",
                 "duplicate",
                 "Mã sản phẩm đã tồn tại");

         return "products/create";
     }

     // Lưu sản phẩm
     try {

         productService.createProduct(productForm);

     } catch (IllegalArgumentException ex) {

         bindingResult.reject(
                 "product.error",
                 ex.getMessage());

         return "products/create";
     }

     // Thông báo thành công
     redirectAttributes.addFlashAttribute(
             "successMessage",
             "Thêm sản phẩm thành công!");

     return "redirect:/products";
 }
//UC-07: Hiển thị biểu mẫu cập nhật
@GetMapping("/manager/products/{id}/edit")
public String showEditForm(
      @PathVariable("id") ProductIdentifier id,
      Model model) {

  var product = productService.findById(id)
          .orElseThrow(() -> new ResponseStatusException(
                  HttpStatus.NOT_FOUND,
                  "Sản phẩm không tồn tại"));

  model.addAttribute("product", product);
  model.addAttribute("productForm",
          productService.getProductForm(id));

  return "products/edit";
}
//UC-07: Xử lý cập nhật sản phẩm
@PostMapping("/manager/products/{id}/edit")
public String updateProduct(
     @PathVariable("id") ProductIdentifier id,

     @Valid @ModelAttribute("productForm")
     ProductForm productForm,

     BindingResult bindingResult,
     Model model,
     RedirectAttributes redirectAttributes) {

 var product = productService.findById(id)
         .orElseThrow(() -> new ResponseStatusException(
                 HttpStatus.NOT_FOUND,
                 "Sản phẩm không tồn tại"));

 model.addAttribute("product", product);

 if (bindingResult.hasErrors()) {
     return "products/edit";
 }

 try {

     productService.updateProduct(id, productForm);

 } catch (IllegalArgumentException ex) {

     bindingResult.reject(
             "product.error",
             ex.getMessage());

     return "products/edit";
 }

 redirectAttributes.addFlashAttribute(
         "successMessage",
         "Cập nhật sản phẩm thành công!");

 return "redirect:/products";
}

//UC-08: Ngừng kinh doanh sản phẩm
@PostMapping("/manager/products/{id}/discontinue")
public String discontinueProduct(
     @PathVariable("id") ProductIdentifier id,
     RedirectAttributes redirectAttributes) {

 try {

     productService.discontinueProduct(id);

     redirectAttributes.addFlashAttribute(
             "successMessage",
             "Ngừng kinh doanh sản phẩm thành công!");

 } catch (IllegalArgumentException ex) {

     redirectAttributes.addFlashAttribute(
             "errorMessage",
             ex.getMessage());
 }

 return "redirect:/products";
}
//Cung cấp danh sách danh mục cho giao diện sản phẩm
@ModelAttribute("categories")
public List<String> populateCategories() {

 return productService.findAllCategories();
}
}
