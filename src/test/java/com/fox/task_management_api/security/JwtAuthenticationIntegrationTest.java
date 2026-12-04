package com.fox.task_management_api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fox.task_management_api.dto.LoginRequest;
import com.fox.task_management_api.dto.RegisterRequest;
import com.fox.task_management_api.model.User;
import com.fox.task_management_api.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class JwtAuthenticationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;
    @Value("${jwt.secret}")

    private String jwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void getTasks_withValidJwt_shouldReturnOk() throws Exception {

        // Create a user in the test database
        User user = new User();
        user.setUsername("jwt-user");
        user.setPassword("password");

        userRepository.save(user);

        // Generate a real JWT for this user
        String token = jwtService.generateToken("jwt-user");

        // Access the protected endpoint using the JWT
        mockMvc.perform(get("/tasks")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token
                        ))
                .andExpect(status().isOk());
    }

    @Test
    void getTasks_withoutJwt_shouldReturnUnauthorized() throws Exception {

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message")
                        .value("Authentication required"))
                .andExpect(jsonPath("$.path").value("/tasks"));
    }

    @Test
    void getTasks_withInvalidJwt_shouldReturnUnauthorized() throws Exception {

        String invalidToken = "this-is-an-invalid-jwt-token";

        mockMvc.perform(get("/tasks")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + invalidToken
                        ))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message")
                        .value("Authentication required"));
    }

    @Test
    void getTasks_withExpiredJwt_shouldReturnUnauthorized() throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(
                jwtSecret.getBytes(StandardCharsets.UTF_8)
        );

        Date now = new Date();

        String expiredToken = Jwts.builder()
                .subject("jwt-user")
                .issuedAt(new Date(now.getTime() - 7200000))
                .expiration(new Date(now.getTime() - 3600000))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void registerAndLogin_withValidCredentials_shouldAccessProtectedEndpoint()
            throws Exception {

        // 1. Create registration request object
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("integration-user");
        registerRequest.setPassword("password123");

        // 2. Register user
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("integration-user"));

        // 3. Create login request object
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("integration-user");
        loginRequest.setPassword("password123");

        // 4. Login
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        // 5. Extract JWT
        String token = loginResult.getResponse().getContentAsString();

        // 6. Access protected endpoint
        mockMvc.perform(get("/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void login_withIncorrectPassword_shouldReturnUnauthorized() throws Exception {

        // 1. Register a user
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("wrong-password-user");
        registerRequest.setPassword("password123");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk());

        // 2. Attempt login with an incorrect password
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("wrong-password-user");
        loginRequest.setPassword("incorrect-password");

        // 3. Verify authentication is rejected
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void register_withExistingUsername_shouldReturnConflict() throws Exception {

        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("duplicate-user");
        registerRequest.setPassword("password123");

        String requestJson = objectMapper.writeValueAsString(registerRequest);

        // First registration should succeed
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk());

        // Second registration with the same username should fail
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isConflict());
    }

    @Test
    void register_withBlankUsername_shouldReturnBadRequest() throws Exception {

        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("");
        registerRequest.setPassword("password123");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_withBlankPassword_shouldReturnBadRequest() throws Exception {

        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("valid-user");
        registerRequest.setPassword("");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_withShortUsername_shouldReturnBadRequest() throws Exception {

        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("ab");
        registerRequest.setPassword("password123");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_withShortPassword_shouldReturnBadRequest() throws Exception {

        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("valid-user");
        registerRequest.setPassword("12345");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest());
    }

}
