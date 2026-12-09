package com.aivle.bookapp.dto;

import com.aivle.bookapp.domain.User;
import lombok.Getter;

// USER-03 내 정보 응답: {"user": {"userId": "...", "role": "user"}}
@Getter
public class MeResponse {

    private final UserInfo user;

    public MeResponse(User user) {
        this.user = new UserInfo(user);
    }

    @Getter
    public static class UserInfo {

        private final String userId;
        private final User.Role role;   // "user"/"admin"으로 직렬화 (@JsonValue)

        public UserInfo(User user) {
            this.userId = user.getUserId();
            this.role = user.getRole();
        }
    }
}
