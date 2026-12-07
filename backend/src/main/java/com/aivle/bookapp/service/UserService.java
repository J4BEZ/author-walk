package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.*;
import com.aivle.bookapp.repository.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    // USER-01. 회원가입 (POST /auth/signup)
    @Transactional
    public void signup(String userId, String password) {

        // 회원 아이디 중복 검증
        validateDuplicateUserId(userId);

        // 비밀번호 해시 처리
        String passwordHash = hashPassword(password);

        // User 객체 생성 및 기본 권한 설정
        User user = new User();
        user.setUserId(userId);
        user.setPasswordHash(passwordHash);
        user.setRole(User.Role.USER);

        // 신규 회원 데이터 저장
        try {
            entityManager.persist(user);
            entityManager.flush();
        } catch (RuntimeException e) {
            if (isDuplicateKeyViolation(e)) {
                throw new DuplicateUserIdException(userId);
            }
            throw e;
        }
    }


    // USER-02. 로그인 (POST /auth/login)
    public User login(String userId, String password) {

        // 회원 아이디 기반 회원 조회
        User user = userRepository.findByUserId(userId)
                .orElseThrow(LoginFailedException::new);

        // 입력 비밀번호와 저장된 비밀번호 해시 비교
        if (!verifyPassword(password, user.getPasswordHash())) {
            throw new LoginFailedException();
        }

        // TODO: 인증 성공 후 JWT 발급 로직 연동
        return user;
    }


    // USER-03. 현재 로그인한 회원 조회 (GET /auth/me)
    public User getCurrentUser(String userId) {

        // TODO: 비밀번호 해시가 제외된 응답 DTO 연동

        // 인증된 사용자 아이디 기반 회원 조회
        return userRepository.findByUserId(userId)
                .orElseThrow(AuthenticationRequiredException::new);
    }


    // USER-04. 아이디 중복확인 (GET /auth/userIdAvailability)
    public boolean isUserIdAvailable(String userId) {
        return !userRepository.existsByUserId(userId);
    }


    // USER-05. 비밀번호 변경 (PATCH /auth/me/password)
    @Transactional
    public void changePassword(
            String userId,
            String currentPassword,
            String newPassword
    ) {
        // 인증된 사용자 아이디 기반 회원 조회
        User user = getCurrentUser(userId);

        // 현재 비밀번호 검증
        if (!verifyPassword(currentPassword, user.getPasswordHash())) {
            throw new PasswordMismatchException();
        }

        // 신규 비밀번호 해시 처리
        String newPasswordHash = hashPassword(newPassword);

        // 회원 비밀번호 변경
        user.setPasswordHash(newPasswordHash);

        // TODO: 기존 토큰 무효화 로직 연동
    }


    // USER-06. 회원 탈퇴 (DELETE /auth/me)
    @Transactional
    public void withdraw(String userId) {

        // TODO: 인증된 사용자 아이디 기반 회원 조회
        // TODO: 회원이 소유한 작품 전체 조회
        // TODO: 회원이 남긴 좋아요 전체 삭제
        // TODO: 회원이 소유한 작품 전체 삭제
        // TODO: 회원 데이터 삭제
        // TODO: DB 커밋 성공 후 표지 이미지 및 썸네일 제거
        // TODO: 기존 토큰 무효화 로직 연동

        // Repository PR 머지 이후 구현 예정
        throw new UnsupportedOperationException("회원 탈퇴 구현 예정");
    }


    // USER-07. 로그아웃 (POST /auth/logout)
    // TODO: 요청에 사용된 토큰 무효화 로직 연동
    // TODO: 인증 담당자와 Service 연동 범위 협의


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

    // DB 중복 키 제약 위반 여부 확인
    private boolean isDuplicateKeyViolation(Throwable e) {
        while (e != null) {
            if (e instanceof ConstraintViolationException violation
                    && "23505".equals(violation.getSQLState())) {
                return true;
            }

            e = e.getCause();
        }

        return false;
    }


    // 공통 비밀번호 해시 및 검증

    // 비밀번호 해시 생성
    private String hashPassword(String password) {
        return passwordEncoder.encode(password);
    }

    // 비밀번호 일치 여부 검증
    private boolean verifyPassword(String password, String passwordHash) {
        return passwordEncoder.matches(password, passwordHash);
    }
}