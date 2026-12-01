package cl.jscarrera.taller.config;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** Límite de solicitudes por clave (p. ej. IP) en ventanas fijas, en memoria (una sola instancia). */
public class RateLimiter {
    private record Window(long start, int count) {}

    private static final int PURGE_THRESHOLD = 10_000;

    private final int limit;
    private final long windowMillis;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimiter(int limit, long windowMillis) {
        this(limit, windowMillis, System::currentTimeMillis);
    }

    RateLimiter(int limit, long windowMillis, LongSupplier clock) {
        this.limit = limit;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    /** Registra una solicitud y devuelve false si la clave superó el límite de la ventana actual. */
    public boolean tryAcquire(String key) {
        long now = clock.getAsLong();
        if (windows.size() > PURGE_THRESHOLD) {
            windows.values().removeIf(w -> now - w.start >= windowMillis);
        }
        boolean[] allowed = {false};
        windows.compute(key, (k, w) -> {
            if (w == null || now - w.start >= windowMillis) {
                allowed[0] = true;
                return new Window(now, 1);
            }
            if (w.count < limit) {
                allowed[0] = true;
                return new Window(w.start, w.count + 1);
            }
            return w;
        });
        return allowed[0];
    }

    public long retryAfterSeconds(String key) {
        Window w = windows.get(key);
        if (w == null) {
            return 0;
        }
        long remaining = windowMillis - (clock.getAsLong() - w.start);
        return Math.max(1, (remaining + 999) / 1000);
    }
}
