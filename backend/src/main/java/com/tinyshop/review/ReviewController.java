package com.tinyshop.review;

import com.tinyshop.common.security.SecurityUtils;
import com.tinyshop.review.dto.ReviewCreateRequest;
import com.tinyshop.review.dto.ReviewResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/api/products/{productId}/reviews")
    public ResponseEntity<Page<ReviewResponse>> list(@PathVariable Long productId, Pageable pageable) {
        return ResponseEntity.ok(reviewService.listByProduct(productId, pageable));
    }

    @PostMapping(value = "/api/reviews", consumes = "multipart/form-data")
    public ResponseEntity<ReviewResponse> create(
            @Valid @ModelAttribute ReviewCreateRequest request,
            @RequestParam(required = false) MultipartFile photo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.create(SecurityUtils.currentEmail(), request, photo));
    }
}
