package cl.jscarrera.taller.auth.controller;

import cl.jscarrera.taller.auth.dto.LoginRequest;
import cl.jscarrera.taller.auth.entity.Permission;
import cl.jscarrera.taller.auth.entity.Role;
import cl.jscarrera.taller.auth.entity.User;
import cl.jscarrera.taller.auth.repository.PermissionRepository;
import cl.jscarrera.taller.auth.repository.RoleRepository;
import cl.jscarrera.taller.auth.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AuthControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    public void setUp() {
        // Create test role with permissions
        Permission permission = Permission.builder()
            .code("TEST_PERMISSION")
            //.name("Test Permission")
            .build();
        permissionRepository.save(permission);

        Role role = Role.builder()
            .code("TEST_ROLE")
            .name("Test Role")
            .permissions(new HashSet<>())
            .build();
        role.getPermissions().add(permission);
        roleRepository.save(role);

        // Create test user
        User user = User.builder()
            .username("testuser")
            .email("testuser@example.com")
            .passwordHash(passwordEncoder.encode("password123"))
            .role(role)
            .active(true)
            .build();
        userRepository.save(user);
    }

    @Test
    public void testLoginSuccess() throws Exception {
        LoginRequest request = LoginRequest.builder()
            .username("testuser")
            .password("password123")
            .build();

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.user.username").value("testuser"))
            .andExpect(jsonPath("$.permissions").isArray());
    }

    @Test
    public void testLoginInvalidPassword() throws Exception {
        LoginRequest request = LoginRequest.builder()
            .username("testuser")
            .password("wrongpassword")
            .build();

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isInternalServerError());
    }

    @Test
    public void testLoginInvalidUser() throws Exception {
        LoginRequest request = LoginRequest.builder()
            .username("nonexistent")
            .password("password123")
            .build();

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isInternalServerError());
    }
}
