package com.wildfire.auth;

import com.wildfire.model.AccountStatus;
import com.wildfire.model.User;
import com.wildfire.repository.UserRepository;
import com.wildfire.util.PasswordHasher;
import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuthenticationService {

    private static final String INVALID_CREDENTIALS = "Invalid email or password.";

    private final UserRepository userRepository;
    private final CustomUserDetailsService customUserDetailsService;
    private final JwtService jwtService;
    private final TokenRevocationService tokenRevocationService;

    public AuthenticationService(UserRepository userRepository,
                                 CustomUserDetailsService customUserDetailsService,
                                 JwtService jwtService,
                                 TokenRevocationService tokenRevocationService) {
        this.userRepository = userRepository;
        this.customUserDetailsService = customUserDetailsService;
        this.jwtService = jwtService;
        this.tokenRevocationService = tokenRevocationService;
    }

    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = CustomUserDetailsService.normalize(request.getEmail());
        String rawPassword = request.getPassword() == null ? "" : request.getPassword();

        // Always perform a password comparison path to reduce timing/oracle differences.
        User user = userRepository.findByEmail(normalizedEmail).orElse(null);
        String hashToCheck = (user != null) ? user.getPasswordHash()
                : "65536:AAAAAAAAAAAAAAAAAAAAAA==:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
        boolean passwordMatches = PasswordHasher.matches(rawPassword, hashToCheck);

        if (user == null || !passwordMatches) {
            // Generic message: do not reveal whether email exists.
            throw new AuthenticationException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        validateAccountStatus(user);

        AuthenticatedUserDetails details = new AuthenticatedUserDetails(
                user.getId(), user.getEmail(), user.getFullName(), user.getPasswordHash(),
                user.getRole(), user.getAccountStatus());
        String token = jwtService.generateToken(details);

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationMs() / 1000,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }

    public CurrentUserResponse getCurrentUser(String email) {
        String normalizedEmail = CustomUserDetailsService.normalize(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new AuthenticationException(HttpStatus.UNAUTHORIZED, "Not authenticated."));
        validateAccountStatus(user);
        return new CurrentUserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getAccountStatus());
    }

    public void logout(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            return;
        }
        String token = bearerToken.startsWith("Bearer ") ? bearerToken.substring(7).trim() : bearerToken.trim();
        if (token.isBlank()) {
            return;
        }
        try {
            Claims claims = jwtService.parseAndValidate(token);
            tokenRevocationService.revoke(claims.getId(), claims.getExpiration() == null ? Instant.now() : claims.getExpiration().toInstant());
        } catch (RuntimeException ignored) {
            // Invalid/expired token: nothing to revoke; logout remains idempotent.
        }
    }

    public AuthenticatedUserDetails validateTokenAndLoadUser(String token) {
        Claims claims = jwtService.parseAndValidate(token);
        String jti = claims.getId();
        if (tokenRevocationService.isRevoked(jti)) {
            throw new AuthenticationException(HttpStatus.UNAUTHORIZED, "Token has been revoked.");
        }
        String email = claims.getSubject();
        String normalizedEmail = CustomUserDetailsService.normalize(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new AuthenticationException(HttpStatus.UNAUTHORIZED, "Not authenticated."));

        // Enforce current server-side status/role (do not trust stale client state).
        validateAccountStatus(user);

        // Also ensure token role claim is not used as authority source beyond matching current user.
        String roleClaim = claims.get("role", String.class);
        if (roleClaim == null || !roleClaim.equals(user.getRole().name())) {
            throw new AuthenticationException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }

        Object uid = claims.get("uid");
        if (uid instanceof Number n && n.longValue() != user.getId()) {
            throw new AuthenticationException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }

        return new AuthenticatedUserDetails(
                user.getId(), user.getEmail(), user.getFullName(), user.getPasswordHash(),
                user.getRole(), user.getAccountStatus());
    }

    private void validateAccountStatus(User user) {
        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new AuthenticationException(HttpStatus.FORBIDDEN, "Account is inactive. Please contact an administrator.");
        }
        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new AuthenticationException(HttpStatus.FORBIDDEN, "Account is suspended. Please contact an administrator.");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new AuthenticationException(HttpStatus.FORBIDDEN, "Account is not eligible to authenticate.");
        }
    }
}
