package com.wildfire.auth;

import com.wildfire.model.AccountStatus;
import com.wildfire.model.Role;

public class LoginResponse {
    private String accessToken;
    private String tokenType;
    private long expiresIn;
    private Long userId;
    private String fullName;
    private String email;
    private Role role;

    public LoginResponse(String accessToken, String tokenType, long expiresIn,
                         Long userId, String fullName, String email, Role role) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public String getAccessToken() { return accessToken; }
    public String getTokenType() { return tokenType; }
    public long getExpiresIn() { return expiresIn; }
    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
}
