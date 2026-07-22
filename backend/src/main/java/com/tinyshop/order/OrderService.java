package com.tinyshop.order;

import com.tinyshop.cart.CartItem;
import com.tinyshop.cart.CartItemRepository;
import com.tinyshop.common.exception.ConflictException;
import com.tinyshop.common.exception.ForbiddenException;
import com.tinyshop.common.exception.NotFoundException;
import com.tinyshop.grade.GradeService;
import com.tinyshop.member.Member;
import com.tinyshop.member.MemberRepository;
import com.tinyshop.order.dto.OrderCreateRequest;
import com.tinyshop.order.dto.OrderItemResponse;
import com.tinyshop.order.dto.OrderResponse;
import com.tinyshop.order.dto.OrderSummaryResponse;
import com.tinyshop.order.dto.ShippingInfoResponse;
import com.tinyshop.payment.Payment;
import com.tinyshop.payment.PaymentRepository;
import com.tinyshop.payment.dto.PaymentResponse;
import com.tinyshop.product.ProductOption;
import com.tinyshop.product.ProductOptionRepository;
import com.tinyshop.review.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final MemberRepository memberRepository;
    private final ProductOptionRepository productOptionRepository;
    private final ShippingInfoRepository shippingInfoRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final GradeService gradeService;

    @Transactional
    public OrderResponse createOrder(String email, OrderCreateRequest request) {
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("회원 정보를 찾을 수 없습니다."));

        List<CartItem> cartItems = request.cartItemIds().stream()
                .map(id -> cartItemRepository.findById(id)
                        .orElseThrow(() -> new NotFoundException("장바구니 항목을 찾을 수 없습니다: " + id)))
                .toList();

        for (CartItem item : cartItems) {
            if (!item.getMember().getEmail().equals(email)) {
                throw new ForbiddenException("본인의 장바구니만 주문할 수 있습니다.");
            }
        }

        // 여러 옵션을 잠글 때 데드락을 피하기 위해 항상 동일한 순서(옵션 id 오름차순)로 잠근다
        List<Long> optionIdsSorted = cartItems.stream()
                .map(ci -> ci.getProductOption().getId())
                .sorted()
                .distinct()
                .toList();

        java.util.Map<Long, ProductOption> lockedOptions = new java.util.HashMap<>();
        for (Long optionId : optionIdsSorted) {
            ProductOption locked = productOptionRepository.findByIdForUpdate(optionId)
                    .orElseThrow(() -> new NotFoundException("상품 옵션을 찾을 수 없습니다."));
            lockedOptions.put(optionId, locked);
        }

        long totalAmount = 0L;
        Order order = new Order(member, 0L);
        BigDecimal discountMultiplier = BigDecimal.ONE.subtract(
                member.getGrade().getDiscountRate().divide(BigDecimal.valueOf(100)));

        for (CartItem item : cartItems) {
            ProductOption option = lockedOptions.get(item.getProductOption().getId());
            if (option.getStockQuantity() < item.getQuantity()) {
                throw new ConflictException("재고가 부족합니다: " + option.getProduct().getName());
            }
            option.decreaseStock(item.getQuantity());

            long unitPrice = BigDecimal.valueOf(option.getProduct().getBasePrice())
                    .multiply(discountMultiplier)
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValue();
            order.addItem(option, item.getQuantity(), unitPrice);
            totalAmount += unitPrice * item.getQuantity();
        }

        order.updateTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);

        ShippingInfo shippingInfo = new ShippingInfo(savedOrder,
                request.shippingInfo().recipientName(), request.shippingInfo().recipientPhone(),
                request.shippingInfo().postcode(), request.shippingInfo().address(), request.shippingInfo().addressDetail());
        shippingInfoRepository.save(shippingInfo);

        String paymentNumber = generatePaymentNumber();
        Payment payment = new Payment(paymentNumber, savedOrder, request.paymentMethod(), totalAmount);
        paymentRepository.save(payment);
        savedOrder.markPaid();

        member.addPurchaseAmount(totalAmount);
        member.changeGrade(gradeService.resolveGradeFor(member.getTotalPurchaseAmount()));

        for (CartItem item : cartItems) {
            cartItemRepository.delete(item);
        }

        return toResponse(savedOrder, shippingInfo, payment);
    }

    public Page<OrderSummaryResponse> myOrders(String email, Pageable pageable) {
        return orderRepository.findByMemberEmailOrderByOrderDateDesc(email, pageable)
                .map(OrderSummaryResponse::from);
    }

    public OrderResponse getMyOrder(String email, Long orderId) {
        Order order = orderRepository.findByIdAndMemberEmail(orderId, email)
                .orElseThrow(() -> new NotFoundException("주문을 찾을 수 없습니다."));
        ShippingInfo shippingInfo = shippingInfoRepository.findAll().stream()
                .filter(s -> s.getOrder().getId().equals(order.getId()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("배송 정보를 찾을 수 없습니다."));
        Payment payment = paymentRepository.findAll().stream()
                .filter(p -> p.getOrder().getId().equals(order.getId()))
                .findFirst()
                .orElse(null);
        return toResponse(order, shippingInfo, payment);
    }

    private OrderResponse toResponse(Order order, ShippingInfo shippingInfo, Payment payment) {
        List<OrderItemResponse> items = order.getItems().stream()
                .sorted(Comparator.comparing(oi -> oi.getId()))
                .map(oi -> OrderItemResponse.from(oi, reviewRepository.existsByOrderItemId(oi.getId())))
                .toList();
        return OrderResponse.of(order, items, ShippingInfoResponse.from(shippingInfo),
                payment == null ? null : PaymentResponse.from(payment));
    }

    private String generatePaymentNumber() {
        return "PAY-" + java.time.LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
