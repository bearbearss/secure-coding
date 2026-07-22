package com.tinyshop.cart;

import com.tinyshop.cart.dto.CartAddRequest;
import com.tinyshop.cart.dto.CartItemResponse;
import com.tinyshop.cart.dto.CartQuantityRequest;
import com.tinyshop.common.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<List<CartItemResponse>> list() {
        return ResponseEntity.ok(cartService.list(SecurityUtils.currentEmail()));
    }

    @PostMapping
    public ResponseEntity<CartItemResponse> add(@Valid @RequestBody CartAddRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cartService.add(SecurityUtils.currentEmail(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CartItemResponse> updateQuantity(@PathVariable Long id, @Valid @RequestBody CartQuantityRequest request) {
        return ResponseEntity.ok(cartService.updateQuantity(SecurityUtils.currentEmail(), id, request.quantity()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id) {
        cartService.remove(SecurityUtils.currentEmail(), id);
        return ResponseEntity.noContent().build();
    }
}
