package com.tinyshop.member;

import com.tinyshop.grade.GradeService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 최초 관리자 계정은 소스코드에 하드코딩하지 않는다.
 * 배포 환경에서 ADMIN_BOOTSTRAP_EMAIL / ADMIN_BOOTSTRAP_PASSWORD 환경변수를 설정했을 때만,
 * 그리고 관리자 계정이 아직 하나도 없을 때만 1회 생성한다.
 */
@Component
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final MemberRepository memberRepository;
    private final GradeService gradeService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = System.getenv("ADMIN_BOOTSTRAP_EMAIL");
        String password = System.getenv("ADMIN_BOOTSTRAP_PASSWORD");

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (memberRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (memberRepository.existsByEmail(email)) {
            Member existing = memberRepository.findByEmail(email).orElseThrow();
            existing.promoteToAdmin();
            log.info("기존 회원 {} 을(를) 관리자로 승격했습니다.", email);
            return;
        }

        Member admin = new Member(email, passwordEncoder.encode(password), "관리자", "010-0000-0000",
                null, null, null, gradeService.findDefaultGrade());
        admin.promoteToAdmin();
        memberRepository.save(admin);
        log.info("초기 관리자 계정 {} 이(가) 생성되었습니다.", email);
    }
}
