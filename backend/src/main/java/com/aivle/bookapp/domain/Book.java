package com.aivle.bookapp.domain;

import com.aivle.bookapp.utils.validation.NoInvisibleChars;
import com.aivle.bookapp.utils.validation.NoZalgo;
import com.aivle.bookapp.utils.validation.NotVisuallyBlank;
import com.aivle.bookapp.utils.validation.SafeTitle;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.Length;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;

@Entity
@Table(name = "books", indexes = @Index(name = "idx_books_user_id", columnList = "user_id"))
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @Column(nullable = false, length = 400)
    @SafeTitle
    private String title;

    @Column(nullable = false, length = 60)
    @NotNull(message = "저자는 필수입니다.")
    @NotVisuallyBlank
    @NoInvisibleChars
    @NoZalgo
    @Pattern(regexp = "\\X{2,15}", message = "작가명은 2~15자여야 합니다.")
    private String author;

    @ColumnDefault("''")
    @NoInvisibleChars(allowNewlines = true)
    @NoZalgo
    @Column(nullable = false, length = Length.LONG32)
    @Pattern(regexp = "\\X{0,500}", message = "작품 소개는 500자 이하여야 합니다.")
    private String description = "";

    @Column(nullable = false, length = Length.LONG32)
    @NotNull(message = "본문은 필수입니다.")
    @NotVisuallyBlank
    @NoInvisibleChars(allowNewlines = true)
    @NoZalgo
    private String content;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", referencedColumnName = "user_id", nullable = false, updatable = false)
    @JsonIgnore
    private User owner;

    @Column(length = 512)
    private String coverImageUrl;

    @Column(length = 512)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String coverThumbnailUrl;

    @Column(nullable = false, updatable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant createdAt;

    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant updatedAt;

    public Book(Long id, String title, String author) {
        this.id = id;
        this.title = title;
        this.author = author;
    }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String getUserId() {
        return owner == null ? null : owner.getUserId();
    }

    @PrePersist
    private void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (updatedAt == null) {
            updatedAt = createdAt;
        }
    }

    @PreUpdate
    private void onUpdate() {
        updatedAt = Instant.now();
    }
}
