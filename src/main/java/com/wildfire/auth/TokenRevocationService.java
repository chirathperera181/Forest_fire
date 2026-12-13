package com.wildfire.auth;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal in-memory token revocation store (logout support).
 *
 * <p>Stateless JWTs cannot be forcibly invalidated server-side without tracking state.
 * This store records revoked token IDs (jti) until their natural expiration so logout
 * takes effect immediately for the current process. Limitation: revocations are not
 * shared across multiple server instances and are cleared on restart.
 */
@Service
public class TokenRevocationService {

    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();

    public void revoke(String jti, Instant expiresAt) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        revoked.put(jti, expiresAt == null ? Instant.now() : expiresAt);
    }

    public boolean isRevoked(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        Instant exp = revoked.get(jti);
        if (exp == null) {
            return false;
        }
        if (exp.isBefore(Instant.now())) {
            revoked.remove(jti);
            return false;
        }
        return true;
    }

    @Scheduled(fixedDelay = 300000)
    public void cleanup() {
        Instant now = Instant.now();
        revoked.entrySet().removeIf(e -> e.getValue() == null || e.getValue().isBefore(now));
    }
}
