package cl.jscarrera.taller.config;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Limita por IP el login (fuerza bruta) y el portal QR público (enumeración de tokens).
 * Nginx fija X-Real-IP con la IP real del cliente; el backend solo es alcanzable desde nginx.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {
    private final boolean enabled;
    private final RateLimiter login;
    private final RateLimiter publicPortal;

    public RateLimitFilter(@Value("${app.rate-limit.enabled:true}") boolean enabled,
                           @Value("${app.rate-limit.login-per-minute:10}") int loginPerMinute,
                           @Value("${app.rate-limit.public-per-minute:60}") int publicPerMinute) {
        this.enabled = enabled;
        this.login = new RateLimiter(loginPerMinute, 60_000);
        this.publicPortal = new RateLimiter(publicPerMinute, 60_000);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        RateLimiter limiter = enabled ? limiterFor(request) : null;
        if (limiter != null) {
            String key = clientIp(request);
            if (!limiter.tryAcquire(key)) {
                response.setStatus(429);
                response.setHeader("Retry-After", String.valueOf(limiter.retryAfterSeconds(key)));
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"status\":429,\"message\":\"Demasiadas solicitudes, intente más tarde\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private RateLimiter limiterFor(HttpServletRequest request) {
        String path = request.getRequestURI();
        if ("POST".equals(request.getMethod()) && path.equals("/api/auth/login")) {
            return login;
        }
        return path.startsWith("/public/v1/") ? publicPortal : null;
    }

    private static String clientIp(HttpServletRequest request) {
        String real = request.getHeader("X-Real-IP");
        return real != null && !real.isBlank() ? real.trim() : request.getRemoteAddr();
    }
}
