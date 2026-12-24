package tr.gov.kurum.tasinir.infrastructure.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Kaba kuvvet koruması: aynı IP + kullanıcı için 15 dakikada 5 hatalı deneme. Tek sunucu için bellektedir. */
@Component
public class LoginThrottle {
    private static final int LIMIT = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private record Failures(int count, Instant since) {}

    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    public boolean blocked(String key) {
        Failures f = failures.get(key);
        if (f == null) return false;
        if (f.since().plus(WINDOW).isBefore(Instant.now())) {
            failures.remove(key);
            return false;
        }
        return f.count() >= LIMIT;
    }

    public void failed(String key) {
        failures.merge(key, new Failures(1, Instant.now()), (old, one) -> new Failures(old.count() + 1, old.since()));
    }

    public void succeeded(String key) { failures.remove(key); }
}
