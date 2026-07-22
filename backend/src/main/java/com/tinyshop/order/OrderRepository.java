package com.tinyshop.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByMemberEmailOrderByOrderDateDesc(String memberEmail, Pageable pageable);

    Optional<Order> findByIdAndMemberEmail(Long id, String memberEmail);
}
