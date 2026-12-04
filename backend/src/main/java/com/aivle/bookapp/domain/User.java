package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true, updatable = false, length = 15,
            check = @CheckConstraint(constraint = "regexp_like(user_id, '^[A-Za-z0-9_]{2,15}$')"))
    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9_]{2,15}", message = "아이디는 영문, 숫자, 밑줄로 2~15자여야 합니다.")
    private String userId;

    @Column(nullable = false)
    @NotBlank
    @JsonIgnore
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "회원 권한은 필수입니다.")
    @ColumnDefault("'user'")
    @Column(nullable = false, length = 16)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Role role = Role.USER;

    @Column(nullable = false, updatable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant createdAt;

    public enum Role {
        USER("user"), ADMIN("admin");

        @EnumeratedValue
        @JsonValue
        private final String value;

        Role(String value) {
            this.value = value;
        }
    }

    @PrePersist
    private void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
