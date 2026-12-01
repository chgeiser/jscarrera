package cl.jscarrera.taller.auth.service;

import cl.jscarrera.taller.auth.dto.LoginRequest;
import cl.jscarrera.taller.auth.dto.LoginResponse;
import cl.jscarrera.taller.auth.dto.UserDTO;
import cl.jscarrera.taller.auth.entity.RefreshToken;
import cl.jscarrera.taller.auth.entity.User;
import cl.jscarrera.taller.auth.repository.RefreshTokenRepository;
import cl.jscarrera.taller.auth.repository.UserRepository;
import cl.jscarrera.taller.auth.security.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AuthService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
            .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        // Mismo error para usuario inactivo o clave errónea: no revela si la cuenta existe.
        if (!user.getActive() || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        var permissions = user.getRole().getPermissions().stream()
            .map(p -> p.getCode())
            .collect(Collectors.toSet());

        String accessToken = tokenProvider.generateAccessToken(user.getUsername(), permissions);
        String refreshToken = tokenProvider.generateRefreshToken(user.getUsername());

        saveRefreshToken(user, refreshToken);

        return LoginResponse.builder()
            .accessToken(accessToken)
            .user(UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole().getCode())
                .active(user.getActive())
                .build())
            .permissions(permissions)
            .build();
    }

    @Transactional
    public void logout(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("User not found"));
        refreshTokenRepository.deleteByUserId(user.getId());
        log.info("User {} logged out", username);
    }

    @Transactional
    public LoginResponse refreshToken(String refreshToken) {
        if (!tokenProvider.isRefreshToken(refreshToken)) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }

        String username = tokenProvider.getUsernameFromToken(refreshToken);
        User user = userRepository.findByUsername(username)
            .filter(User::getActive)
            .orElseThrow(() -> new BadCredentialsException("Invalid or expired refresh token"));

        var permissions = user.getRole().getPermissions().stream()
            .map(p -> p.getCode())
            .collect(Collectors.toSet());

        String newAccessToken = tokenProvider.generateAccessToken(user.getUsername(), permissions);

        return LoginResponse.builder()
            .accessToken(newAccessToken)
            .user(UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole().getCode())
                .active(user.getActive())
                .build())
            .permissions(permissions)
            .build();
    }

    private void saveRefreshToken(User user, String token) {
        String tokenHash = hashToken(token);
        RefreshToken refreshToken = RefreshToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();
        refreshTokenRepository.save(refreshToken);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }
}
