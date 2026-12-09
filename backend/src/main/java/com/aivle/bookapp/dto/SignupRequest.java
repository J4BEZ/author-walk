package com.aivle.bookapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;

// USER-01 회원가입 요청
@Getter
@NoArgsConstructor
public class SignupRequest {

    @NotBlank(message = "아이디를 입력해 주세요.")
    @Pattern(regexp = "[A-Za-z0-9_]{2,15}",
            message = "아이디는 영문, 숫자, 밑줄로 2~15자여야 합니다.")
    private String userId;

    @NotBlank(message = "비밀번호를 입력해 주세요.")
    @Pattern(regexp = "(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,15}",
            message = "비밀번호는 공백 없이 8~15자, 영문·숫자·특수문자를 포함해야 합니다.")
    private String password;
}
