package com.aivle.bookapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 좋아요 토글 API 응답 DTO
 *
 * 기존 API 명세: { "likes": 1 }
 * 변경 제안: { "liked": true, "likes": 1 }
 *
 * liked: 현재 회원의 좋아요 여부
 * likes: 해당 작품의 전체 좋아요 수
 *
 * 최신 PR에서는 작품 응답 DTO에 liked, likes를 포함하도록 정의함.
 * TODO: 좋아요 토글 API의 최종 응답 형식은 협의 후 확정
 */

@Getter
@AllArgsConstructor
public class BookLikeResponse {

    private boolean liked;
    private long likes;
}