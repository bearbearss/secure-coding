package com.tinyshop.member;

import com.tinyshop.common.security.SecurityUtils;
import com.tinyshop.member.dto.ChangePasswordRequest;
import com.tinyshop.member.dto.MemberResponse;
import com.tinyshop.member.dto.MemberUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 로그인한 본인 정보만 조회/수정 가능 — 이메일은 토큰에서만 추출하며 요청 파라미터로 받지 않는다 (IDOR 방지). */
@RestController
@RequestMapping("/api/members/me")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping
    public ResponseEntity<MemberResponse> getMe() {
        return ResponseEntity.ok(memberService.getMe(SecurityUtils.currentEmail()));
    }

    @PutMapping
    public ResponseEntity<MemberResponse> updateProfile(@Valid @RequestBody MemberUpdateRequest request) {
        return ResponseEntity.ok(memberService.updateProfile(SecurityUtils.currentEmail(), request));
    }

    @PatchMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        memberService.changePassword(SecurityUtils.currentEmail(), request);
        return ResponseEntity.noContent().build();
    }
}
