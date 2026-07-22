package com.tinyshop.order;

import com.tinyshop.common.security.SecurityUtils;
import com.tinyshop.order.dto.OrderCreateRequest;
import com.tinyshop.order.dto.OrderResponse;
import com.tinyshop.order.dto.OrderSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 주문 조회는 항상 토큰의 이메일로 소유권을 검증한다 — URL의 id만으로 타인의 주문을 열람할 수 없다 (IDOR 방지). */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(SecurityUtils.currentEmail(), request));
    }

    @GetMapping
    public ResponseEntity<Page<OrderSummaryResponse>> myOrders(Pageable pageable) {
        return ResponseEntity.ok(orderService.myOrders(SecurityUtils.currentEmail(), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> detail(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getMyOrder(SecurityUtils.currentEmail(), id));
    }
}
