package com.wildfire.util;

import com.wildfire.dto.UserResponse;
import com.wildfire.model.User;

/**
 * Maps between {@link User} entities and DTOs.
 *
 * <p>Centralizes conversion so controllers/services do not duplicate mapping logic
 * and so sensitive fields (passwordHash) are never exposed.
 */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        if (user == null) {
            return null;
        }
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getAccountStatus(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
