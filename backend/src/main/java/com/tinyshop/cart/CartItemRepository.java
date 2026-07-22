package com.tinyshop.cart;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByMemberEmailOrderByAddedAtDesc(String memberEmail);

    Optional<CartItem> findByMemberEmailAndProductOptionId(String memberEmail, Long productOptionId);

    Optional<CartItem> findByIdAndMemberEmail(Long id, String memberEmail);

    void deleteByMemberEmailAndId(String memberEmail, Long id);

    void deleteByMemberEmail(String memberEmail);
}
