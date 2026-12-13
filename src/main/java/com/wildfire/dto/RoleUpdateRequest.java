package com.wildfire.dto;

import com.wildfire.model.Role;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for changing a user's role.
 */
public class RoleUpdateRequest {

    @NotNull(message = "Role is required")
    private Role role;

    public RoleUpdateRequest() {
    }

    public RoleUpdateRequest(Role role) {
        this.role = role;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
