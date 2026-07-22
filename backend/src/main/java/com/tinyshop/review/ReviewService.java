package com.tinyshop.review;

import com.tinyshop.common.exception.ConflictException;
import com.tinyshop.common.exception.ForbiddenException;
import com.tinyshop.common.storage.FileStorageService;
import com.tinyshop.order.OrderItem;
import com.tinyshop.order.OrderItemRepository;
import com.tinyshop.review.dto.ReviewCreateRequest;
import com.tinyshop.review.dto.ReviewResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderItemRepository orderItemRepository;
    private final FileStorageService fileStorageService;

    public Page<ReviewResponse> listByProduct(Long productId, Pageable pageable) {
        return reviewRepository.findByProductId(productId, pageable).map(ReviewResponse::from);
    }

    @Transactional
    public ReviewResponse create(String email, ReviewCreateRequest request, MultipartFile photo) {
        // 주문상세(OrderItem)가 실제로 이 회원의 것인지 확인 -> 실구매자만 작성 가능 + IDOR 방지를 동시에 만족
        OrderItem orderItem = orderItemRepository.findByIdAndOrderMemberEmail(request.orderItemId(), email)
                .orElseThrow(() -> new ForbiddenException("본인이 구매한 상품에 대해서만 리뷰를 작성할 수 있습니다."));

        if (reviewRepository.existsByOrderItemId(orderItem.getId())) {
            throw new ConflictException("이미 리뷰를 작성한 주문 상품입니다.");
        }

        String photoUrl = (photo != null && !photo.isEmpty()) ? fileStorageService.store(photo, "reviews") : null;

        Review review = new Review(orderItem, orderItem.getOrder().getMember(), orderItem.getProductOption(),
                request.rating(), request.content(), photoUrl);
        return ReviewResponse.from(reviewRepository.save(review));
    }
}
