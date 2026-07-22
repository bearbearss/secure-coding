package com.tinyshop.product;

import com.tinyshop.product.dto.ProductCreateRequest;
import com.tinyshop.product.dto.ProductDetailResponse;
import com.tinyshop.product.dto.ProductOptionRequest;
import com.tinyshop.product.dto.ProductOptionResponse;
import com.tinyshop.product.dto.ProductSummaryResponse;
import com.tinyshop.product.dto.ProductUpdateRequest;
import com.tinyshop.product.dto.StockUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/api/products")
    public ResponseEntity<Page<ProductSummaryResponse>> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            Pageable pageable) {
        return ResponseEntity.ok(productService.list(categoryId, keyword, pageable));
    }

    @GetMapping("/api/products/{id}")
    public ResponseEntity<ProductDetailResponse> detail(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getDetail(id));
    }

    @PostMapping("/api/admin/products")
    public ResponseEntity<ProductDetailResponse> create(@Valid @RequestBody ProductCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @PutMapping("/api/admin/products/{id}")
    public ResponseEntity<ProductDetailResponse> update(@PathVariable Long id, @Valid @RequestBody ProductUpdateRequest request) {
        return ResponseEntity.ok(productService.update(id, request));
    }

    @PostMapping("/api/admin/products/{id}/options")
    public ResponseEntity<ProductOptionResponse> addOption(@PathVariable Long id, @Valid @RequestBody ProductOptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.addOption(id, request));
    }

    @PatchMapping("/api/admin/products/options/{optionId}/stock")
    public ResponseEntity<ProductOptionResponse> updateStock(@PathVariable Long optionId, @Valid @RequestBody StockUpdateRequest request) {
        return ResponseEntity.ok(productService.updateStock(optionId, request));
    }
}
