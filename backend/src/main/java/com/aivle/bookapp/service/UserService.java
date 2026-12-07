package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.DuplicateUserIdException;
import com.aivle.bookapp.exception.UserNotFoundException;
import com.aivle.bookapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class UserService {

    private final UserRepository userRepository;

    // 회원가입 (POST /auth/signup)
    // TODO: 회원가입 요청 DTO 및 유효성 검증 방식 확인
    // TODO: 회원 아이디 중복 검증 및 비밀번호 해시 처리
    // TODO: 기본 권한(user) 및 생성일 설정 후 회원 저장

    // 로그인 (POST /auth/login)
    // TODO: 회원 아이디 조회 및 비밀번호 일치 여부 검증
    // TODO: JWT 인증 구현 방식 확인 후 연동

    // 현재 로그인한 회원 조회 (GET /auth/me)
    // TODO: 인증된 사용자 정보 전달 방식 확인 후 회원 조회 연동
    // TODO: 비밀번호 해시가 제외된 응답 DTO 적용

    // 공통 비즈니스 로직
    // 회원 아이디 기반 조회
    public User findByUserId(String userId) {
        return userRepository.findByUserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    // 회원 아이디 중복 검증
    public void validateDuplicateUserId(String userId) {
        if (userRepository.existsByUserId(userId)) {
            throw new DuplicateUserIdException(userId);
        }
    }

    // 비밀번호 암호화 및 검증
    // TODO: 비밀번호 해시 처리 방식 및 기존 Argon2id 호환성 확인
}
