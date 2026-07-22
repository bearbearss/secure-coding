package com.tinyshop.member;

import com.tinyshop.common.exception.NotFoundException;
import com.tinyshop.common.exception.UnauthorizedException;
import com.tinyshop.member.dto.ChangePasswordRequest;
import com.tinyshop.member.dto.MemberResponse;
import com.tinyshop.member.dto.MemberUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberResponse getMe(String email) {
        return MemberResponse.from(getMemberOrThrow(email));
    }

    @Transactional
    public MemberResponse updateProfile(String email, MemberUpdateRequest request) {
        Member member = getMemberOrThrow(email);
        member.updateProfile(request.name(), request.phone(), request.postcode(), request.address(), request.addressDetail());
        return MemberResponse.from(member);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        Member member = getMemberOrThrow(email);
        if (!passwordEncoder.matches(request.currentPassword(), member.getPassword())) {
            throw new UnauthorizedException("현재 비밀번호가 올바르지 않습니다.");
        }
        member.changePassword(passwordEncoder.encode(request.newPassword()));
    }

    private Member getMemberOrThrow(String email) {
        return memberRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("회원 정보를 찾을 수 없습니다."));
    }
}
