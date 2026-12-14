package com.promowise.controller;

import com.promowise.dto.ProductDtos.ProductDto;
import com.promowise.dto.ProductDtos.ProductRequestDto;
import com.promowise.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product catalog and margin management")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "List all products")
    public List<ProductDto> getProducts(
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String search
    ) {
        return productService.getProducts(category, search);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new product")
    public ProductDto createProduct(@Valid @RequestBody ProductRequestDto request) {
        return productService.createProduct(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing product")
    public ProductDto updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequestDto request) {
        return productService.updateProduct(id, request);
    }
}
