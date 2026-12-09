package com.aivle.bookapp.dto;

import com.aivle.bookapp.utils.validation.NoInvisibleChars;
import com.aivle.bookapp.utils.validation.NoZalgo;
import com.aivle.bookapp.utils.validation.NotVisuallyBlank;
import com.aivle.bookapp.utils.validation.SafeTitle;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

// BOOK-07 작품 요약 및 분석 요청
@Getter
@NoArgsConstructor
public class BookAnalysisRequest {

    // BOOK-03 작품 제목 규칙과 동일
    @SafeTitle
    private String title;

    // BOOK-03 작품 본문 규칙과 동일 (길이 상한은 구현 시 확정)
    @NotNull(message = "본문은 필수입니다.")
    @NotVisuallyBlank
    @NoInvisibleChars(allowNewlines = true)
    @NoZalgo
    private String content;
}
