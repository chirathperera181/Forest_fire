package com.wildfire;

import com.wildfire.model.AccountStatus;
import com.wildfire.model.Role;
import com.wildfire.model.User;
import com.wildfire.repository.UserRepository;
import com.wildfire.util.PasswordHasher;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = WildfireSpringBootApplication.class)
class AuthenticationIntegrationTests {

    @Autowired WebApplicationContext context;
    @Autowired UserRepository userRepository;
    @Autowired ObjectMapper objectMapper;
    @Autowired com.wildfire.auth.JwtService jwtService;

    MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        userRepository.deleteAll();
    }

    @Test
    void loginSuccess_returnsTokenAndSafeUser() throws Exception {
        createUser("Admin User", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "admin@example.com", "password", "Password123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value("admin@example.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void loginFails_wrongPassword_generic401() throws Exception {
        createUser("Admin User", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "admin@example.com", "password", "wrong"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void loginFails_nonexistentEmail_generic401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "nobody@example.com", "password", "whatever"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void loginFails_inactiveAndSuspended() throws Exception {
        createUser("Inactive", "inactive@example.com", "Password123!", Role.REPORTER, AccountStatus.INACTIVE);
        createUser("Suspended", "suspended@example.com", "Password123!", Role.REPORTER, AccountStatus.SUSPENDED);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "inactive@example.com", "password", "Password123!"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "suspended@example.com", "password", "Password123!"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginNormalizesEmail() throws Exception {
        createUser("Admin User", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "ADMIN@Example.com", "password", "Password123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@example.com"));
    }

    @Test
    void protectedEndpoint_requiresAuth_and_enforcesAdminRole() throws Exception {
        createUser("Admin", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);
        createUser("Reporter", "reporter@example.com", "Password123!", Role.REPORTER, AccountStatus.ACTIVE);
        createUser("Officer", "officer@example.com", "Password123!", Role.FOREST_OFFICER, AccountStatus.ACTIVE);
        createUser("Monitor", "monitor@example.com", "Password123!", Role.MONITORING_OFFICER, AccountStatus.ACTIVE);

        mockMvc.perform(get("/api/users")).andExpect(status().isUnauthorized());

        String adminToken = loginAndGetToken("admin@example.com", "Password123!");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String reporterToken = loginAndGetToken("reporter@example.com", "Password123!");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isForbidden());

        String officerToken = loginAndGetToken("officer@example.com", "Password123!");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isForbidden());

        String monitorToken = loginAndGetToken("monitor@example.com", "Password123!");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + monitorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void me_returnsCurrentUser_and_logoutRevokesToken() throws Exception {
        createUser("Admin", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);
        String token = loginAndGetToken("admin@example.com", "Password123!");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@example.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"));

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidAndExpiredTokens_areRejected() throws Exception {
        createUser("Admin", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());

        // Expired token
        com.wildfire.auth.JwtService shortLived = new com.wildfire.auth.JwtService(
                "test-only-jwt-secret-32-bytes-minimum-123456", 1);
        // manually init
        java.lang.reflect.Method init = com.wildfire.auth.JwtService.class.getDeclaredMethod("init");
        init.setAccessible(true);
        init.invoke(shortLived);
        var details = new com.wildfire.auth.AuthenticatedUserDetails(1L, "admin@example.com", "Admin", "hash", Role.ADMIN, AccountStatus.ACTIVE);
        String expired = shortLived.generateToken(details);
        Thread.sleep(5);
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangeTakesEffectOnSubsequentRequests() throws Exception {
        User admin = createUser("Admin", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);
        User reporter = createUser("Reporter", "reporter@example.com", "Password123!", Role.REPORTER, AccountStatus.ACTIVE);

        String adminToken = loginAndGetToken("admin@example.com", "Password123!");
        String reporterToken = loginAndGetToken("reporter@example.com", "Password123!");

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isForbidden());

        // Promote reporter to ADMIN using admin token
        mockMvc.perform(patch("/api/users/" + reporter.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("role", "ADMIN"))))
                .andExpect(status().isOk());

        // Existing token now contains old role claim; server must reject due to role mismatch.
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isUnauthorized());

        // Re-login gets new role
        String newToken = loginAndGetToken("reporter@example.com", "Password123!");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk());
    }

    @Test
    void jwtService_generatesAndRejectsInvalid() throws Exception {
        createUser("Admin", "admin@example.com", "Password123!", Role.ADMIN, AccountStatus.ACTIVE);
        String token = loginAndGetToken("admin@example.com", "Password123!");
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.isTokenValid(token + "tampered")).isFalse();
        assertThat(jwtService.isTokenValid("")).isFalse();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        Map<?, ?> body = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        return (String) body.get("accessToken");
    }

    private User createUser(String name, String email, String rawPassword, Role role, AccountStatus status) {
        User user = new User(name, email.toLowerCase(), PasswordHasher.hash(rawPassword), role, status);
        return userRepository.save(user);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
