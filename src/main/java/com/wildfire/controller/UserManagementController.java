package com.wildfire.controller;

import com.wildfire.dto.AccountStatusUpdateRequest;
import com.wildfire.dto.RoleUpdateRequest;
import com.wildfire.dto.UserCreateRequest;
import com.wildfire.dto.UserResponse;
import com.wildfire.dto.UserUpdateRequest;
import com.wildfire.service.UserManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API for user management (Phase 2 backend foundation).
 *
 * <p>Thin controller: validation and HTTP mapping only; business logic lives in
 * {@link UserManagementService}. No authentication/authorization in this phase.
 */
@RestController
@RequestMapping("/api/users")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserCreateRequest request) {
        UserResponse created = userManagementService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userManagementService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userManagementService.getUserById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(@PathVariable Long id,
                                                   @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(userManagementService.updateUser(id, request));
    }

    @PatchMapping("/{id}/role")
    public ResponseEntity<UserResponse> changeRole(@PathVariable Long id,
                                                   @Valid @RequestBody RoleUpdateRequest request,
                                                   org.springframework.security.core.Authentication authentication) {
        preventSelfModification(id, authentication, "change your own role");
        return ResponseEntity.ok(userManagementService.changeRole(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserResponse> changeAccountStatus(@PathVariable Long id,
                                                            @Valid @RequestBody AccountStatusUpdateRequest request,
                                                            org.springframework.security.core.Authentication authentication) {
        preventSelfModification(id, authentication, "change your own account status");
        return ResponseEntity.ok(userManagementService.changeAccountStatus(id, request));
    }

    private void preventSelfModification(Long targetId,
                                         org.springframework.security.core.Authentication authentication,
                                         String action) {
        if (authentication != null && authentication.getPrincipal() instanceof com.wildfire.auth.AuthenticatedUserDetails details) {
            if (details.getId() != null && details.getId().equals(targetId)) {
                throw new com.wildfire.exception.InvalidUserDataException("Administrators cannot " + action + ".");
            }
        }
    }
}

