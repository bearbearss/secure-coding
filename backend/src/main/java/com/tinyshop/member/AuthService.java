package com.tinyshop.member;

import com.tinyshop.common.config.AppProperties;
import com.tinyshop.common.exception.AccountLockedException;
import com.tinyshop.common.exception.BusinessException;
import com.tinyshop.common.exception.ConflictException;
import com.tinyshop.common.exception.UnauthorizedException;
import com.tinyshop.common.security.JwtTokenProvider;
import com.tinyshop.grade.Grade;
import com.tinyshop.grade.GradeService;
import com.tinyshop.member.dto.LoginRequest;
import com.tinyshop.member.dto.LoginResponse;
import com.tinyshop.member.dto.MemberResponse;
import com.tinyshop.member.dto.SignupRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private static final String GENERIC_LOGIN_FAILURE_MESSAGE = "이메일 또는 비밀번호가 올바르지 않습니다.";

    private final MemberRepository memberRepository;
    private final GradeService gradeService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AppProperties appProperties;

    public MemberResponse signup(SignupRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new ConflictException("이미 가입된 이메일입니다.");
        }
        Grade defaultGrade = gradeService.findDefaultGrade();
        Member member = new Member(
                request.email(),
                passwordEncoder.encode(request.password()),
                request.name(),
                request.phone(),
                request.postcode(),
                request.address(),
                request.addressDetail(),
                defaultGrade
        );
        return MemberResponse.from(memberRepository.save(member));
    }

    // 로그인 실패 횟수/잠금 기록은 이후 UnauthorizedException 등이 던져지더라도 반드시 커밋되어야 한다.
    // 기본 @Transactional은 RuntimeException 발생 시 전체를 롤백하므로, 이 메서드에서는 그 롤백을 막는다.
    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse login(LoginRequest request) {
        Member member = memberRepository.findByEmail(request.email())
                .orElseThrow(() -> new UnauthorizedException(GENERIC_LOGIN_FAILURE_MESSAGE));

        if (member.isLocked()) {
            throw new AccountLockedException("로그인 시도 횟수를 초과하여 계정이 잠시 잠겼습니다. 잠시 후 다시 시도해 주세요.");
        }

        if (!passwordEncoder.matches(request.password(), member.getPassword())) {
            member.registerLoginFailure(appProperties.login().maxAttempts(), appProperties.login().lockoutMinutes());
            memberRepository.save(member);
            throw new UnauthorizedException(GENERIC_LOGIN_FAILURE_MESSAGE);
        }

        member.resetLoginFailures();
        memberRepository.save(member);

        String token = jwtTokenProvider.generateAccessToken(member.getEmail(), member.getRole().name());
        return LoginResponse.of(token, appProperties.jwt().accessTokenExpirationMs(), MemberResponse.from(member));
    }
}
