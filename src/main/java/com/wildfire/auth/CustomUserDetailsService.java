package com.wildfire.auth;

import com.wildfire.model.AccountStatus;
import com.wildfire.model.User;
import com.wildfire.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String normalizedEmail = normalize(username);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        // Only ACTIVE accounts are eligible; status is also enforced during login.
        if (user.getAccountStatus() == null || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new UsernameNotFoundException("User account is not active");
        }
        return new AuthenticatedUserDetails(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPasswordHash(),
                user.getRole(),
                user.getAccountStatus()
        );
    }

    public User loadActiveUserByEmail(String email) {
        String normalizedEmail = normalize(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new AuthenticationException(org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "Invalid email or password."));
        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new AuthenticationException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "Account is inactive. Please contact an administrator.");
        }
        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new AuthenticationException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "Account is suspended. Please contact an administrator.");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new AuthenticationException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "Account is not eligible to authenticate.");
        }
        return user;
    }

    public static String normalize(String email) {
        if (email == null) {
            return "";
        }
        return email.trim().toLowerCase();
    }
}
