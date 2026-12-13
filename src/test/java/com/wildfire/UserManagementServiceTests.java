package com.wildfire;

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
import com.wildfire.repository.UserRepository;
import com.wildfire.service.UserManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = WildfireSpringBootApplication.class)
class UserManagementServiceTests {

    @Autowired
    private UserManagementService userManagementService;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void createUser_success() {
        UserResponse created = userManagementService.createUser(validCreateRequest("Alice Smith", "alice@example.com"));

        assertNotNull(created.getId());
        assertEquals("Alice Smith", created.getFullName());
        assertEquals("alice@example.com", created.getEmail());
        assertEquals(Role.REPORTER, created.getRole());
        assertEquals(AccountStatus.ACTIVE, created.getAccountStatus());
        assertNotNull(created.getCreatedAt());
        assertNotNull(created.getUpdatedAt());

        // Password hash must be stored but never exposed by the response DTO.
        var entity = userRepository.findById(created.getId()).orElseThrow();
        assertNotNull(entity.getPasswordHash());
        assertFalse(entity.getPasswordHash().isBlank());
        assertFalse(entity.getPasswordHash().equals("Password123!"));
    }

    @Test
    void createUser_duplicateEmail_rejected() {
        userManagementService.createUser(validCreateRequest("Alice Smith", "alice@example.com"));

        UserCreateRequest duplicate = validCreateRequest("Alice Two", "ALICE@example.com");
        assertThrows(DuplicateEmailException.class, () -> userManagementService.createUser(duplicate));
    }

    @Test
    void getUserById_success() {
        UserResponse created = userManagementService.createUser(validCreateRequest("Bob Jones", "bob@example.com"));

        UserResponse found = userManagementService.getUserById(created.getId());

        assertEquals(created.getId(), found.getId());
        assertEquals("bob@example.com", found.getEmail());
    }

    @Test
    void getAllUsers_returnsAll() {
        userManagementService.createUser(validCreateRequest("User One", "one@example.com"));
        userManagementService.createUser(validCreateRequest("User Two", "two@example.com"));

        List<UserResponse> users = userManagementService.getAllUsers();

        assertEquals(2, users.size());
    }

    @Test
    void updateUser_updatesOnlyProvidedFields() {
        UserResponse created = userManagementService.createUser(validCreateRequest("Carol White", "carol@example.com"));

        UserUpdateRequest update = new UserUpdateRequest();
        update.setFullName("Carol Updated");

        UserResponse updated = userManagementService.updateUser(created.getId(), update);

        assertEquals("Carol Updated", updated.getFullName());
        assertEquals("carol@example.com", updated.getEmail());
        assertEquals(Role.REPORTER, updated.getRole());
    }

    @Test
    void updateUser_rejectsDuplicateEmail() {
        userManagementService.createUser(validCreateRequest("User One", "one@example.com"));
        UserResponse second = userManagementService.createUser(validCreateRequest("User Two", "two@example.com"));

        UserUpdateRequest update = new UserUpdateRequest();
        update.setEmail("one@example.com");

        assertThrows(DuplicateEmailException.class, () -> userManagementService.updateUser(second.getId(), update));
    }

    @Test
    void changeRole_success() {
        UserResponse created = userManagementService.createUser(validCreateRequest("Dave Green", "dave@example.com"));

        UserResponse updated = userManagementService.changeRole(created.getId(), new RoleUpdateRequest(Role.ADMIN));

        assertEquals(Role.ADMIN, updated.getRole());
    }

    @Test
    void activateDeactivateSuspend_success() {
        UserResponse created = userManagementService.createUser(validCreateRequest("Eve Black", "eve@example.com"));

        UserResponse deactivated = userManagementService.deactivateUser(created.getId());
        assertEquals(AccountStatus.INACTIVE, deactivated.getAccountStatus());

        UserResponse suspended = userManagementService.suspendUser(created.getId());
        assertEquals(AccountStatus.SUSPENDED, suspended.getAccountStatus());

        UserResponse activated = userManagementService.activateUser(created.getId());
        assertEquals(AccountStatus.ACTIVE, activated.getAccountStatus());
    }

    @Test
    void changeAccountStatus_success() {
        UserResponse created = userManagementService.createUser(validCreateRequest("Frank Blue", "frank@example.com"));

        UserResponse updated = userManagementService.changeAccountStatus(
                created.getId(), new AccountStatusUpdateRequest(AccountStatus.SUSPENDED));

        assertEquals(AccountStatus.SUSPENDED, updated.getAccountStatus());
    }

    @Test
    void getUserById_notFound_throws() {
        assertThrows(UserNotFoundException.class, () -> userManagementService.getUserById(99999L));
    }

    @Test
    void isEmailRegistered_returnsExpectedValue() {
        userManagementService.createUser(validCreateRequest("Grace Red", "grace@example.com"));

        assertTrue(userManagementService.isEmailRegistered("grace@example.com"));
        assertTrue(userManagementService.isEmailRegistered("GRACE@example.com"));
        assertFalse(userManagementService.isEmailRegistered("missing@example.com"));
    }

    @Test
    void createUser_invalidData_throws() {
        UserCreateRequest invalid = new UserCreateRequest(" ", "bad-email", "", null, null);
        assertThrows(InvalidUserDataException.class, () -> userManagementService.createUser(invalid));
    }

    private UserCreateRequest validCreateRequest(String name, String email) {
        return new UserCreateRequest(name, email, "Password123!", Role.REPORTER, AccountStatus.ACTIVE);
    }
}
