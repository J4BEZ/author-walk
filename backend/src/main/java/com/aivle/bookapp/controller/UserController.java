package com.aivle.bookapp.controller;

import com.aivle.bookapp.auth.LoginToken;
import com.aivle.bookapp.auth.LoginUser;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.LoginRequest;
import com.aivle.bookapp.dto.MeResponse;
import com.aivle.bookapp.dto.PasswordChangeRequest;
import com.aivle.bookapp.dto.SignupRequest;
import com.aivle.bookapp.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // USER-01 회원가입
    @PostMapping("/signup")
    public ResponseEntity<Map<String, String>> signup(@Valid @RequestBody SignupRequest request) {
        userService.signup(request.getUserId(), request.getPassword());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", request.getUserId() + " 성공적으로 생성되었습니다."));
    }

    // USER-02 로그인
    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest request) {
        String token = userService.login(request.getUserId(), request.getPassword());
        return Map.of("token", token);
    }

    // USER-03 내 정보 조회
    @GetMapping("/me")
    public MeResponse me(@LoginUser String userId) {
        User user = userService.findAuthenticatedUser(userId);
        return new MeResponse(user);
    }

    // USER-04 아이디 중복 확인
    @GetMapping("/userIdAvailability")
    public Map<String, Boolean> checkUserId(
            @RequestParam
            @Pattern(regexp = "[A-Za-z0-9_]{2,15}", message = "아이디는 영문, 숫자, 밑줄로 2~15자여야 합니다.")
            String userId) {
        return Map.of("available", userService.isUserIdAvailable(userId));
    }

    // USER-05 비밀번호 변경
    @PatchMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            @LoginUser String userId,
            @Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(userId, request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }

    // USER-06 회원 탈퇴 (소유 작품·좋아요 함께 삭제)
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@LoginUser String userId) {
        userService.withdraw(userId);
        return ResponseEntity.noContent().build();
    }

    // USER-07 로그아웃
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@LoginToken String tokenHash) {
        userService.logout(tokenHash);
        return ResponseEntity.noContent().build();
    }
}
