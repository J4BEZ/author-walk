package com.aivle.bookapp.exception;

public class BookAccessDeniedException extends RuntimeException {
    public BookAccessDeniedException() {
        super("권한이 없습니다.");
    }
}