package com.aivle.bookapp.dto;

import com.aivle.bookapp.utils.validation.NoInvisibleChars;
import com.aivle.bookapp.utils.validation.NoZalgo;
import com.aivle.bookapp.utils.validation.NotVisuallyBlank;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;

@Getter
public class BookUpdateRequest {

    // 수정 가능한 필드
    @NotVisuallyBlank
    @Pattern(regexp = "\\X{0,100}",
            message = "제목은 100자 이하여야 합니다.")
    @NoZalgo
    @NoInvisibleChars
    private String title;

    @NotVisuallyBlank
    @NoInvisibleChars
    @NoZalgo
    @Pattern(regexp = "\\X{2,15}",
            message = "작가명은 2~15자여야 합니다.")
    private String author;

    @NoInvisibleChars(allowNewlines = true)
    @NoZalgo
    @Pattern(regexp = "\\X{0,500}",
            message = "작품 소개는 500자 이하여야 합니다.")
    private String description;

    @NotVisuallyBlank
    @NoInvisibleChars(allowNewlines = true)
    @NoZalgo
    private String content;

    private String coverImageUrl;


    // 필드 전달 여부
    @JsonIgnore
    private boolean titleProvided;
    @JsonIgnore
    private boolean authorProvided;
    @JsonIgnore
    private boolean descriptionProvided;
    @JsonIgnore
    private boolean contentProvided;
    @JsonIgnore
    private boolean coverImageUrlProvided;


    // 필드별 Setter 및 전달 여부 기록
    @JsonSetter("title")
    public void setTitle(String title) {
        this.title = title;
        this.titleProvided = true;
    }

    @JsonSetter("author")
    public void setAuthor(String author) {
        this.author = author;
        this.authorProvided = true;
    }

    @JsonSetter("description")
    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    @JsonSetter("content")
    public void setContent(String content) {
        this.content = content;
        this.contentProvided = true;
    }

    @JsonSetter("coverImageUrl")
    public void setCoverImageUrl(String coverImageUrl) {
        this.coverImageUrl = coverImageUrl;
        this.coverImageUrlProvided = true;
    }


    // 명시적으로 전달된 null 검증
    // 메서드 이름이 errors 의 키가 됨 (isTitle -> "title")
    @AssertTrue(message = "제목은 필수입니다.")
    public boolean isTitle() {
        return !titleProvided || title != null;
    }

    @AssertTrue(message = "저자는 필수입니다.")
    public boolean isAuthor() {
        return !authorProvided || author != null;
    }

    @AssertTrue(message = "작품 소개는 null일 수 없습니다.")
    public boolean isDescription() {
        return !descriptionProvided || description != null;
    }

    @AssertTrue(message = "본문은 필수입니다.")
    public boolean isContent() {
        return !contentProvided || content != null;
    }
}