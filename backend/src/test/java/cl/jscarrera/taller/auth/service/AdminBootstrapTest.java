package cl.jscarrera.taller.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import cl.jscarrera.taller.auth.entity.Role;
import cl.jscarrera.taller.auth.entity.User;
import cl.jscarrera.taller.auth.repository.RoleRepository;
import cl.jscarrera.taller.auth.repository.UserRepository;

class AdminBootstrapTest {
    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private AdminBootstrap bootstrap(String password) {
        AdminBootstrap b = new AdminBootstrap(users, roles, encoder);
        ReflectionTestUtils.setField(b, "username", "admin");
        ReflectionTestUtils.setField(b, "email", "admin@x.cl");
        ReflectionTestUtils.setField(b, "password", password);
        return b;
    }

    @Test
    void createsAdminOnEmptyDatabase() {
        when(users.count()).thenReturn(0L);
        when(roles.findByCode("ADMIN")).thenReturn(Optional.of(Role.builder().code("ADMIN").build()));

        bootstrap("una-clave-larga-123").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("admin");
        assertThat(encoder.matches("una-clave-larga-123", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void doesNothingWithoutPasswordOrWhenUsersExist() {
        bootstrap("").run(null);
        when(users.count()).thenReturn(1L);
        bootstrap("una-clave-larga-123").run(null);

        verify(users, never()).save(any());
    }

    @Test
    void rejectsShortPassword() {
        when(users.count()).thenReturn(0L);

        assertThatThrownBy(() -> bootstrap("corta").run(null)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void allowsShortPasswordOnlyWhenWeakFlagIsEnabled() {
        when(users.count()).thenReturn(0L);
        when(roles.findByCode("ADMIN")).thenReturn(Optional.of(Role.builder().code("ADMIN").build()));
        AdminBootstrap b = bootstrap("admin");
        ReflectionTestUtils.setField(b, "allowWeakPassword", true);

        b.run(null);

        verify(users).save(any());
    }
}
