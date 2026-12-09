package com.aivle.bookapp.dto;

import com.aivle.bookapp.utils.validation.NoInvisibleChars;
import com.aivle.bookapp.utils.validation.NoZalgo;
import com.aivle.bookapp.utils.validation.NotVisuallyBlank;
import com.aivle.bookapp.utils.validation.SafeTitle;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;

// BOOK-08 AI 표지 생성 요청
@Getter
@NoArgsConstructor
public class CoverGenerationRequest {

    // BOOK-03 작품 제목 규칙과 동일
    @SafeTitle
    private String title;

    // BOOK-03 작가명 규칙과 동일
    @NotNull(message = "저자는 필수입니다.")
    @NotVisuallyBlank
    @NoInvisibleChars
    @NoZalgo
    @Pattern(regexp = "\\X{2,15}", message = "작가명은 2~15자여야 합니다.")
    private String author;

    // BOOK-07 장르 길이 상한 적용
    @NotNull(message = "장르는 필수입니다.")
    @NotVisuallyBlank
    @Pattern(regexp = "\\X{1,100}", message = "장르는 100자 이하여야 합니다.")
    private String genre;

    // BOOK-07 요약 길이 상한 적용
    @NotNull(message = "요약은 필수입니다.")
    @NotVisuallyBlank
    @NoInvisibleChars(allowNewlines = true)
    @Pattern(regexp = "\\X{1,2000}", message = "요약은 2,000자 이하여야 합니다.")
    private String summary;

    // 선택 값, 없으면 서버 기본값 medium 사용
    @Pattern(regexp = "low|medium|high|auto",
            message = "품질은 low, medium, high, auto 중 하나여야 합니다.")
    private String quality;
}
