package com.tinyshop.cart;

import com.tinyshop.cart.dto.CartAddRequest;
import com.tinyshop.cart.dto.CartItemResponse;
import com.tinyshop.common.exception.ConflictException;
import com.tinyshop.common.exception.ForbiddenException;
import com.tinyshop.common.exception.NotFoundException;
import com.tinyshop.member.Member;
import com.tinyshop.member.MemberRepository;
import com.tinyshop.product.ProductOption;
import com.tinyshop.product.ProductOptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final MemberRepository memberRepository;
    private final ProductOptionRepository productOptionRepository;

    public List<CartItemResponse> list(String email) {
        return cartItemRepository.findByMemberEmailOrderByAddedAtDesc(email).stream()
                .map(CartItemResponse::from)
                .toList();
    }

    @Transactional
    public CartItemResponse add(String email, CartAddRequest request) {
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("회원 정보를 찾을 수 없습니다."));
        ProductOption option = productOptionRepository.findById(request.productOptionId())
                .orElseThrow(() -> new NotFoundException("상품 옵션을 찾을 수 없습니다."));

        var existing = cartItemRepository.findByMemberEmailAndProductOptionId(email, option.getId());
        if (existing.isPresent()) {
            CartItem item = existing.get();
            ensureStockAvailable(option, item.getQuantity() + request.quantity());
            item.increaseQuantity(request.quantity());
            return CartItemResponse.from(item);
        }

        ensureStockAvailable(option, request.quantity());
        CartItem saved = cartItemRepository.save(new CartItem(member, option, request.quantity()));
        return CartItemResponse.from(saved);
    }

    @Transactional
    public CartItemResponse updateQuantity(String email, Long cartItemId, int quantity) {
        CartItem item = getOwnedItem(email, cartItemId);
        ensureStockAvailable(item.getProductOption(), quantity);
        item.changeQuantity(quantity);
        return CartItemResponse.from(item);
    }

    @Transactional
    public void remove(String email, Long cartItemId) {
        CartItem item = getOwnedItem(email, cartItemId);
        cartItemRepository.delete(item);
    }

    private CartItem getOwnedItem(String email, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new NotFoundException("장바구니 항목을 찾을 수 없습니다."));
        if (!item.getMember().getEmail().equals(email)) {
            // 존재 여부를 감추기 위해 404와 동일하게 취급하지 않고 403으로 명확히 거부한다
            throw new ForbiddenException("본인의 장바구니만 수정할 수 있습니다.");
        }
        return item;
    }

    private void ensureStockAvailable(ProductOption option, int requestedQuantity) {
        if (option.getStockQuantity() < requestedQuantity) {
            throw new ConflictException("재고가 부족합니다.");
        }
    }
}
