package cl.jscarrera.taller.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.auth.entity.User;
import cl.jscarrera.taller.auth.repository.RoleRepository;
import cl.jscarrera.taller.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Crea el primer administrador en una base vacía cuando se define BOOTSTRAP_ADMIN_PASSWORD.
 * No hace nada si ya existe algún usuario; la clave nunca queda en las migraciones.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    @Value("${app.bootstrap.admin-username:admin}")
    private String username;

    @Value("${app.bootstrap.admin-email:admin@localhost}")
    private String email;

    @Value("${app.bootstrap.admin-password:}")
    private String password;

    /** Solo para ambientes de prueba locales: permite claves cortas como "admin". */
    @Value("${app.bootstrap.allow-weak-password:false}")
    private boolean allowWeakPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (password == null || password.isBlank() || users.count() > 0) {
            return;
        }
        if (!allowWeakPassword && password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                "BOOTSTRAP_ADMIN_PASSWORD debe tener al menos " + MIN_PASSWORD_LENGTH + " caracteres");
        }
        var role = roles.findByCode("ADMIN")
            .orElseThrow(() -> new IllegalStateException("No existe el rol ADMIN; revise las migraciones"));
        users.save(User.builder()
            .username(username).email(email).fullName("Administrador")
            .passwordHash(encoder.encode(password)).role(role).active(true).build());
        log.info("Usuario administrador inicial '{}' creado. Quite BOOTSTRAP_ADMIN_PASSWORD del .env.", username);
    }
}
