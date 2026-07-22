package com.tinyshop.member;

import com.tinyshop.grade.Grade;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {

    @Id
    @Column(length = 255)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(length = 10)
    private String postcode;

    @Column(length = 255)
    private String address;

    @Column(name = "address_detail", length = 255)
    private String addressDetail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;

    @Column(name = "total_purchase_amount", nullable = false)
    private Long totalPurchaseAmount = 0L;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.USER;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "lock_until")
    private LocalDateTime lockUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Member(String email, String password, String name, String phone,
                  String postcode, String address, String addressDetail, Grade grade) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.phone = phone;
        this.postcode = postcode;
        this.address = address;
        this.addressDetail = addressDetail;
        this.grade = grade;
        this.role = Role.USER;
        this.totalPurchaseAmount = 0L;
        this.createdAt = LocalDateTime.now();
    }

    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    public void updateProfile(String name, String phone, String postcode, String address, String addressDetail) {
        this.name = name;
        this.phone = phone;
        this.postcode = postcode;
        this.address = address;
        this.addressDetail = addressDetail;
    }

    public void addPurchaseAmount(long amount) {
        this.totalPurchaseAmount += amount;
    }

    public void changeGrade(Grade grade) {
        this.grade = grade;
    }

    public void promoteToAdmin() {
        this.role = Role.ADMIN;
    }

    public void registerLoginFailure(int maxAttempts, int lockoutMinutes) {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockUntil = LocalDateTime.now().plusMinutes(lockoutMinutes);
        }
    }

    public void resetLoginFailures() {
        this.failedLoginAttempts = 0;
        this.lockUntil = null;
    }

    public boolean isLocked() {
        return lockUntil != null && lockUntil.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Member other)) return false;
        return email != null && email.equals(other.email);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(email);
    }
}
