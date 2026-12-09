package com.aivle.bookapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

// BOOK-08 AI 표지 생성 응답 (작품에 자동 저장되지 않음)
@Getter
@AllArgsConstructor
public class CoverGenerationResponse {

    // data:image/png;base64,... 형식의 미리보기 이미지
    private String coverImageDataUrl;
}
