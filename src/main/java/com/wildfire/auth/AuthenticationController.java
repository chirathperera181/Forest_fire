package com.wildfire.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginRequest normalized = new LoginRequest(request.getEmail() == null ? null : request.getEmail().trim(), request.getPassword());
        return ResponseEntity.ok(authenticationService.login(normalized));
    }

    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> me(Authentication authentication) {
        // Principal is set by JwtAuthenticationFilter after server-side token validation.
        AuthenticatedUserDetails principal = (AuthenticatedUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(authenticationService.getCurrentUser(principal.getEmail()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authenticationService.logout(authorization);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully."));
    }
}
