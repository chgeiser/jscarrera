package cl.jscarrera.taller.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import cl.jscarrera.taller.auth.entity.User;
import cl.jscarrera.taller.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;

/** Resuelve el id del usuario autenticado (el principal del JWT es el username). */
@Component
@RequiredArgsConstructor
public class CurrentUser {
    private final UserRepository userRepository;

    public Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            return null;
        }
        return userRepository.findByUsername(auth.getName()).map(User::getId).orElse(null);
    }
}
