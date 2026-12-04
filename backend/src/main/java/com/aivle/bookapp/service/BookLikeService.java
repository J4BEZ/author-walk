package com.aivle.bookapp.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookLikeService {

    // TODO: BookLikeRepository 연동

    // 회원별 좋아요 여부 조회 (liked)
    // TODO: 해당 회원의 작품 좋아요 등록 여부 확인

    // 작품별 좋아요 총합 조회 (likes)
    // TODO: 해당 작품의 전체 좋아요 수 조회

    // 좋아요 토글 (POST /books/{id}/likes)
    // TODO: 인증된 회원 및 작품 조회
    // TODO: 좋아요 등록 여부에 따라 등록 또는 취소
    // TODO: 변경된 liked 및 likes 반환
    // TODO: 중복 방지 및 동시성 처리
}
