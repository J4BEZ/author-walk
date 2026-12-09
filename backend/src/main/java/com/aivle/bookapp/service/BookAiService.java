package com.aivle.bookapp.service;

import com.aivle.bookapp.client.OpenAIClient;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.BookAnalysisRequest;
import com.aivle.bookapp.dto.BookAnalysisResponse;
import com.aivle.bookapp.dto.CoverGenerationRequest;
import com.aivle.bookapp.dto.CoverGenerationResponse;
import com.aivle.bookapp.exception.AiFeatureAccessDeniedException;
import com.aivle.bookapp.exception.ExternalApiErrorException;
import com.aivle.bookapp.exception.InvalidCoverImageException;
import com.aivle.bookapp.utils.image.CoverUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookAiService {

    private final UserService userService;
    private final CoverUtil coverUtil;
    private final OpenAIClient openAIClient;

    // BOOK-07 작품 요약 및 분석
    public BookAnalysisResponse analyze(
            String userId, BookAnalysisRequest request) {

        userService.findAuthenticatedUser(userId);

        BookAnalysisResponse response = openAIClient.analyzeBook(
                request.getTitle(),
                request.getContent()
        );

        return validateAnalysis(response);
    }

    public CoverGenerationResponse generateCover(
            String userId, CoverGenerationRequest request) {

        User user = userService.findAuthenticatedUser(userId);

        // 구독 정책 확정 전까지 관리자만 AI 표지 생성 허용
        if (user.getRole() != User.Role.ADMIN) {
            throw new AiFeatureAccessDeniedException(
                    "AI 표지 생성 권한이 없습니다.");
        }

        // TODO: 구독 기반 AI 표지 생성 권한 및 한도 확인

        String coverDataUrl = openAIClient.generateCover(
                request.getTitle(),
                request.getAuthor(),
                null,
                request.getGenre(),
                request.getSummary(),
                request.getQuality()
        );

        return validateGeneratedCover(coverDataUrl);
    }

    private CoverGenerationResponse validateGeneratedCover(
            String coverImageDataUrl) {

        if (coverImageDataUrl == null ||
                !coverImageDataUrl.startsWith("data:image/png;base64,")) {
            throw new ExternalApiErrorException(
                    "잘못된 AI 표지 이미지 형식입니다.");
        }

        try {
            coverUtil.validateCover(coverImageDataUrl);
        } catch (InvalidCoverImageException e) {
            throw new ExternalApiErrorException(
                    "생성된 표지 이미지가 유효하지 않습니다.", e);
        }

        return new CoverGenerationResponse(coverImageDataUrl);
    }

    private BookAnalysisResponse validateAnalysis(
            BookAnalysisResponse response) {

        if (response == null) {
            throw new ExternalApiErrorException(
                    "작품 분석 응답이 비어 있습니다.");
        }

        validateText(response.getGenre(), 100, "장르");
        validateText(response.getIntroduction(), 500, "작품 소개");
        validateText(response.getSummary(), 2000, "요약");

        List<String> warnings = response.getWarnings();

        if (warnings == null) {
            warnings = List.of();
        }

        if (warnings.size() > 5) {
            throw new ExternalApiErrorException(
                    "주의 사항은 최대 5개까지 허용됩니다.");
        }

        for (String warning : warnings) {
            validateText(warning, 300, "주의 사항");
        }

        return new BookAnalysisResponse(
                response.getGenre(),
                response.getIntroduction(),
                response.getSummary(),
                warnings
        );
    }

    private void validateText(
            String text, int maxLength, String fieldName) {

        if (text == null || text.isBlank()) {
            throw new ExternalApiErrorException(
                    fieldName + " 값이 비어 있습니다.");
        }

        if (text.length() > maxLength) {
            throw new ExternalApiErrorException(
                    fieldName + "의 최대 길이를 초과했습니다.");
        }
    }
}