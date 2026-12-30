package com.inventory.product.web;

import java.util.List;

import com.inventory.common.web.PageResponse;
import com.inventory.product.ProductFilter;
import com.inventory.product.ProductResponse;
import com.inventory.product.ProductService;
import com.inventory.product.ProductSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
class ProductController {

    private final ProductService productService;

    ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    PageResponse<ProductResponse> list(
            @Valid @ModelAttribute ProductFilter filter, @PageableDefault(sort = "productSku") Pageable pageable) {
        return PageResponse.from(productService.findAll(filter, pageable));
    }

    @GetMapping("/categories")
    List<String> categories() {
        return productService.findCategories();
    }

    @GetMapping("/summary")
    ProductSummaryResponse summary() {
        return productService.summarize();
    }
}
