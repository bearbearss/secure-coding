package com.tinyshop.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByOrderItemId(Long orderItemId);

    Optional<Review> findByOrderItemId(Long orderItemId);

    @Query("select r from Review r where r.productOption.product.id = :productId order by r.createdAt desc")
    Page<Review> findByProductId(@Param("productId") Long productId, Pageable pageable);

    @Query("select avg(r.rating) from Review r where r.productOption.product.id = :productId")
    Double findAverageRatingByProductId(@Param("productId") Long productId);

    @Query("select count(r) from Review r where r.productOption.product.id = :productId")
    long countByProductId(@Param("productId") Long productId);
}
