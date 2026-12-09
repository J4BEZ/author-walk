package com.aivle.bookapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

// BOOK-07 작품 요약 및 분석 응답
@Getter
@AllArgsConstructor
public class BookAnalysisResponse {

    private String genre;           // 장르, 최대 100자
    private String introduction;    // 독자용 작품 소개, 최대 500자
    private String summary;         // 표지 제작용 요약, 최대 2,000자
    private List<String> warnings;  // 주의 사항, 최대 5개, 없으면 []
}
