package com.aivle.bookapp.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

// USER-02 로그인 요청 (형식 검증 없음: 실패는 모두 401로 통일)
@Getter
@NoArgsConstructor
public class LoginRequest {

    private String userId;
    private String password;
}
