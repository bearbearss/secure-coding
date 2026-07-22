package com.tinyshop.grade;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GradeRepository extends JpaRepository<Grade, Long> {

    Optional<Grade> findByName(String name);

    List<Grade> findAllByOrderByMinPurchaseAmountDesc();
}
