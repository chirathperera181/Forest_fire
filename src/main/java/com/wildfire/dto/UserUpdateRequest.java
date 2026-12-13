package com.wildfire.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating user details.
 *
 * <p>All fields are optional: only non-null values are applied, preventing accidental
 * null-overwrites. Email, when provided, is validated and checked for uniqueness.
 */
public class UserUpdateRequest {

    @Size(max = 150, message = "Full name must be at most 150 characters")
    private String fullName;

    @Email(message = "Email must be a valid email address")
    @Size(max = 254, message = "Email must be at most 254 characters")
    private String email;

    /**
     * Optional new password. When provided, it is hashed before storage.
     */
    @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
    private String password;

    public UserUpdateRequest() {
    }

    public UserUpdateRequest(String fullName, String email, String password) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
