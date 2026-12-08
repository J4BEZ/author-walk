package com.aivle.bookapp.service;

import com.aivle.bookapp.auth.AuthTokenManager;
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
    private final AuthTokenManager authTokenManager;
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
    @Transactional // 세션을 저장하므로 쓰기
    public String login(String userId, String password) {

        User user = authenticate(userId, password);

        // 인증 성공 후 세션을 만들고 토큰 발급
        return authTokenManager.issue(user.getUserId());
    }

    // 로그인 회원 및 비밀번호 검증
    public User authenticate(String userId, String password) {

        if (userId == null || userId.isBlank()
                || password == null || password.isBlank()) {
            throw new LoginFailedException();
        }

        User user = userRepository.findByUserId(userId)
                .orElseThrow(LoginFailedException::new);

        if (!verifyPassword(password, user.getPasswordHash())) {
            throw new LoginFailedException();
        }

        return user;
    }

    // USER-03. 현재 로그인한 회원 조회 (GET /auth/me)
    public User getCurrentUser(String authorization) {

        // TODO: JWT 검증 및 사용자 아이디 추출
        // TODO: findAuthenticatedUser(userId) 호출

        throw new UnsupportedOperationException("JWT 인증 구현 예정");
    }

    // 인증된 사용자 아이디 기반 회원 조회
    public User findAuthenticatedUser(String userId) {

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
        User user = findAuthenticatedUser(userId);

        // TODO: 기존 토큰 무효화 로직 연동
        changePassword(user, currentPassword, newPassword);
    }

    // 회원 비밀번호 변경 로직
    public void changePassword(
            User user,
            String currentPassword,
            String newPassword
    ) {
        // 현재 비밀번호 검증
        if (!verifyPassword(currentPassword, user.getPasswordHash())) {
            throw new PasswordMismatchException();
        }

        // 신규 비밀번호 해시 처리
        String newPasswordHash = hashPassword(newPassword);

        // 회원 비밀번호 변경
        user.setPasswordHash(newPasswordHash);
    }


    // USER-06. 회원 탈퇴 (DELETE /auth/me)
    @Transactional
    public void withdraw(String authorization) {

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
    public void logout(String authorization) {
        // TODO: JWT 검증
        // TODO: 요청에 사용된 토큰 무효화
        throw new UnsupportedOperationException("로그아웃 구현 예정");
    }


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