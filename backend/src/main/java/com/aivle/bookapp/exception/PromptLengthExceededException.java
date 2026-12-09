package com.aivle.bookapp.exception;

public class PromptLengthExceededException extends RuntimeException {

    public PromptLengthExceededException(String message) {
        super(message);
    }
}