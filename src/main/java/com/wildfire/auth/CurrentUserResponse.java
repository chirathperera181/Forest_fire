package com.wildfire.auth;

import com.wildfire.model.AccountStatus;
import com.wildfire.model.Role;

public class CurrentUserResponse {
    private Long userId;
    private String fullName;
    private String email;
    private Role role;
    private AccountStatus accountStatus;

    public CurrentUserResponse(Long userId, String fullName, String email, Role role, AccountStatus accountStatus) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.accountStatus = accountStatus;
    }

    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public AccountStatus getAccountStatus() { return accountStatus; }
}
