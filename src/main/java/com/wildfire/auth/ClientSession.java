package com.wildfire.auth;

import org.springframework.stereotype.Component;

/**
 * In-memory client-side session for the JavaFX desktop app.
 * Stores only safe user info and the access token (never password/hash).
 */
@Component
public class ClientSession {

    private volatile String accessToken;
    private volatile Long userId;
    private volatile String fullName;
    private volatile String email;
    private volatile String role;

    public synchronized void setSession(String accessToken, Long userId, String fullName, String email, String role) {
        this.accessToken = accessToken;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public synchronized void clear() {
        this.accessToken = null;
        this.userId = null;
        this.fullName = null;
        this.email = null;
        this.role = null;
    }

    public boolean isAuthenticated() {
        return accessToken != null && !accessToken.isBlank();
    }

    public String getAccessToken() { return accessToken; }
    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
}
