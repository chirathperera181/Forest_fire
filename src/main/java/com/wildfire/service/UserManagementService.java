package com.wildfire.service;

import com.wildfire.dto.AccountStatusUpdateRequest;
import com.wildfire.dto.RoleUpdateRequest;
import com.wildfire.dto.UserCreateRequest;
import com.wildfire.dto.UserResponse;
import com.wildfire.dto.UserUpdateRequest;
import com.wildfire.exception.DuplicateEmailException;
import com.wildfire.exception.InvalidUserDataException;
import com.wildfire.exception.UserNotFoundException;
import com.wildfire.model.AccountStatus;
import com.wildfire.model.Role;
import com.wildfire.model.User;
import com.wildfire.repository.UserRepository;
import com.wildfire.util.PasswordHasher;
import com.wildfire.util.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for user management operations.
 *
 * <p>Keeps validation and state transitions in the service layer; controllers remain thin.
 */
@Service
@Transactional
public class UserManagementService {

    private final UserRepository userRepository;

    public UserManagementService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse createUser(UserCreateRequest request) {
        validateCreateRequest(request);
        String normalizedEmail = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        AccountStatus status = request.getAccountStatus() != null
                ? request.getAccountStatus()
                : AccountStatus.ACTIVE;

        User user = new User(
                request.getFullName().trim(),
                normalizedEmail,
                PasswordHasher.hash(request.getPassword()),
                request.getRole(),
                status
        );

        User saved = userRepository.save(user);
        return UserMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return UserMapper.toResponse(findUserById(id));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + normalizedEmail));
        return UserMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsersByRole(Role role) {
        if (role == null) {
            throw new InvalidUserDataException("Role is required.");
        }
        return userRepository.findByRole(role).stream()
                .map(UserMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsersByAccountStatus(AccountStatus status) {
        if (status == null) {
            throw new InvalidUserDataException("Account status is required.");
        }
        return userRepository.findByAccountStatus(status).stream()
                .map(UserMapper::toResponse)
                .toList();
    }

    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        if (request == null) {
            throw new InvalidUserDataException("Update request is required.");
        }

        User user = findUserById(id);

        if (request.getFullName() != null) {
            String fullName = request.getFullName().trim();
            if (fullName.isEmpty()) {
                throw new InvalidUserDataException("Full name must not be blank.");
            }
            user.setFullName(fullName);
        }

        if (request.getEmail() != null) {
            String normalizedEmail = normalizeEmail(request.getEmail());
            if (!normalizedEmail.equalsIgnoreCase(user.getEmail())
                    && userRepository.existsByEmail(normalizedEmail)) {
                throw new DuplicateEmailException(normalizedEmail);
            }
            user.setEmail(normalizedEmail);
        }

        if (request.getPassword() != null) {
            if (request.getPassword().isBlank()) {
                throw new InvalidUserDataException("Password must not be blank.");
            }
            user.setPasswordHash(PasswordHasher.hash(request.getPassword()));
        }

        return UserMapper.toResponse(userRepository.save(user));
    }

    public UserResponse changeRole(Long id, RoleUpdateRequest request) {
        if (request == null || request.getRole() == null) {
            throw new InvalidUserDataException("Role is required.");
        }
        User user = findUserById(id);
        user.setRole(request.getRole());
        return UserMapper.toResponse(userRepository.save(user));
    }

    public UserResponse changeAccountStatus(Long id, AccountStatusUpdateRequest request) {
        if (request == null || request.getAccountStatus() == null) {
            throw new InvalidUserDataException("Account status is required.");
        }
        User user = findUserById(id);
        user.setAccountStatus(request.getAccountStatus());
        return UserMapper.toResponse(userRepository.save(user));
    }

    public UserResponse activateUser(Long id) {
        User user = findUserById(id);
        user.setAccountStatus(AccountStatus.ACTIVE);
        return UserMapper.toResponse(userRepository.save(user));
    }

    public UserResponse deactivateUser(Long id) {
        User user = findUserById(id);
        user.setAccountStatus(AccountStatus.INACTIVE);
        return UserMapper.toResponse(userRepository.save(user));
    }

    public UserResponse suspendUser(Long id) {
        User user = findUserById(id);
        user.setAccountStatus(AccountStatus.SUSPENDED);
        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public boolean isEmailRegistered(String email) {
        return userRepository.existsByEmail(normalizeEmail(email));
    }

    private User findUserById(Long id) {
        if (id == null) {
            throw new InvalidUserDataException("User id is required.");
        }
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private void validateCreateRequest(UserCreateRequest request) {
        if (request == null) {
            throw new InvalidUserDataException("Create user request is required.");
        }
        if (request.getFullName() == null || request.getFullName().isBlank()) {
            throw new InvalidUserDataException("Full name is required.");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new InvalidUserDataException("Email is required.");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new InvalidUserDataException("Password is required.");
        }
        if (request.getRole() == null) {
            throw new InvalidUserDataException("Role is required.");
        }
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidUserDataException("Email is required.");
        }
        return email.trim().toLowerCase();
    }
}
