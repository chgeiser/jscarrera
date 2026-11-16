package cl.jscarrera.taller.auth.controller;

import cl.jscarrera.taller.auth.dto.LoginRequest;
import cl.jscarrera.taller.auth.dto.LoginResponse;
import cl.jscarrera.taller.auth.dto.UserDTO;
import cl.jscarrera.taller.auth.service.AuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        log.info("Login attempt for user: {}", request.getUsername());
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, 
                String.format("refreshToken=%s; Path=/; HttpOnly; Secure; SameSite=Strict", "token"))
            .body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        log.info("Getting current user: {}", authentication.getName());
        return ResponseEntity.ok(UserDTO.builder()
            .username(authentication.getName())
            .build());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            authService.logout(authentication.getName());
            log.info("User logged out: {}", authentication.getName());
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshToken(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }
        String token = authHeader.substring(7);
        LoginResponse response = authService.refreshToken(token);
        return ResponseEntity.ok(response);
    }
}
