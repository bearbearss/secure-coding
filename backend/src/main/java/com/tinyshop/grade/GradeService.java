package com.tinyshop.grade;

import com.tinyshop.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeService {

    private final GradeRepository gradeRepository;

    public Grade findDefaultGrade() {
        return gradeRepository.findByName("일반")
                .orElseThrow(() -> new NotFoundException("기본 등급이 존재하지 않습니다."));
    }

    /** 누적 구매금액에 해당하는 최고 등급을 반환한다. */
    public Grade resolveGradeFor(long totalPurchaseAmount) {
        List<Grade> gradesDesc = gradeRepository.findAllByOrderByMinPurchaseAmountDesc();
        return gradesDesc.stream()
                .filter(g -> totalPurchaseAmount >= g.getMinPurchaseAmount())
                .findFirst()
                .orElseThrow(() -> new NotFoundException("등급 정보가 존재하지 않습니다."));
    }

    public List<Grade> findAll() {
        return gradeRepository.findAllByOrderByMinPurchaseAmountDesc();
    }
}
