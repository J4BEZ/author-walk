package com.aivle.bookapp.exception;

public class LoginFailedException extends RuntimeException {

    public LoginFailedException() {
        super("아이디 또는 비밀번호가 맞지 않습니다.");
    }
}