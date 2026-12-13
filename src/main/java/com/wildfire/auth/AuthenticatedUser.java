package com.wildfire.auth;

import java.time.Instant;

public record AuthenticatedUser(Long id, String email, String fullName, com.wildfire.model.Role role,
                                com.wildfire.model.AccountStatus accountStatus, String tokenId, Instant expiresAt) {
}
