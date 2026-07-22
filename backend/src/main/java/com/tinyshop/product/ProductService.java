package com.tinyshop.product;

import com.tinyshop.category.Category;
import com.tinyshop.category.CategoryService;
import com.tinyshop.common.exception.ConflictException;
import com.tinyshop.common.exception.NotFoundException;
import com.tinyshop.product.dto.ProductCreateRequest;
import com.tinyshop.product.dto.ProductDetailResponse;
import com.tinyshop.product.dto.ProductOptionRequest;
import com.tinyshop.product.dto.ProductOptionResponse;
import com.tinyshop.product.dto.ProductSummaryResponse;
import com.tinyshop.product.dto.ProductUpdateRequest;
import com.tinyshop.product.dto.StockUpdateRequest;
import com.tinyshop.review.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductOptionRepository productOptionRepository;
    private final CategoryService categoryService;
    private final ReviewRepository reviewRepository;

    public Page<ProductSummaryResponse> list(Long categoryId, String keyword, Pageable pageable) {
        Page<Product> page;
        if (categoryId != null) {
            page = productRepository.findByCategoryId(categoryId, pageable);
        } else if (StringUtils.hasText(keyword)) {
            page = productRepository.findByNameContainingIgnoreCase(keyword, pageable);
        } else {
            page = productRepository.findAll(pageable);
        }
        return page.map(ProductSummaryResponse::from);
    }

    public ProductDetailResponse getDetail(Long productId) {
        Product product = getOrThrow(productId);
        return toDetail(product);
    }

    @Transactional
    public ProductDetailResponse create(ProductCreateRequest request) {
        if (productRepository.existsByProductCode(request.productCode())) {
            throw new ConflictException("이미 등록된 상품코드입니다.");
        }
        Category category = categoryService.getOrThrow(request.categoryId());
        Product product = new Product(request.productCode(), request.name(), request.basePrice(),
                request.manufacturer(), request.description(), category);
        for (ProductOptionRequest optionRequest : request.options()) {
            product.addOption(optionRequest.size(), optionRequest.color(), optionRequest.stockQuantity());
        }
        Product saved = productRepository.save(product);
        return toDetail(saved);
    }

    @Transactional
    public ProductDetailResponse update(Long productId, ProductUpdateRequest request) {
        Product product = getOrThrow(productId);
        Category category = categoryService.getOrThrow(request.categoryId());
        product.update(request.name(), request.basePrice(), request.manufacturer(), request.description(), category);
        return toDetail(product);
    }

    @Transactional
    public ProductOptionResponse addOption(Long productId, ProductOptionRequest request) {
        Product product = getOrThrow(productId);
        productOptionRepository.findByProductIdAndSizeAndColor(productId, request.size(), request.color())
                .ifPresent(o -> {
                    throw new ConflictException("이미 존재하는 사이즈/색상 조합입니다.");
                });
        ProductOption option = product.addOption(request.size(), request.color(), request.stockQuantity());
        productRepository.save(product);
        return ProductOptionResponse.from(option);
    }

    @Transactional
    public ProductOptionResponse updateStock(Long optionId, StockUpdateRequest request) {
        ProductOption option = productOptionRepository.findById(optionId)
                .orElseThrow(() -> new NotFoundException("상품 옵션을 찾을 수 없습니다."));
        option.changeStock(request.stockQuantity());
        return ProductOptionResponse.from(option);
    }

    public Product getOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("상품을 찾을 수 없습니다."));
    }

    private ProductDetailResponse toDetail(Product product) {
        var options = product.getOptions().stream().map(ProductOptionResponse::from).toList();
        Double avgRating = reviewRepository.findAverageRatingByProductId(product.getId());
        long reviewCount = reviewRepository.countByProductId(product.getId());
        return ProductDetailResponse.of(product, options, avgRating, reviewCount);
    }
}
