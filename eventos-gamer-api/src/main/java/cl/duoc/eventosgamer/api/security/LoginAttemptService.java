package cl.duoc.eventosgamer.api.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

// Bloqueo temporal tras varios intentos fallidos: mitiga ataques de fuerza bruta (OWASP A07).
@Service
public class LoginAttemptService {

    static final int MAX_INTENTOS = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);

    private record Estado(int fallidos, Instant bloqueadoHasta) {
    }

    private final Map<String, Estado> intentos = new ConcurrentHashMap<>();

    public boolean bloqueado(String email) {
        Estado estado = intentos.get(email);
        return estado != null && estado.bloqueadoHasta() != null && Instant.now().isBefore(estado.bloqueadoHasta());
    }

    public void fallido(String email) {
        intentos.compute(email, (k, actual) -> {
            int fallidos = (actual == null || actual.bloqueadoHasta() != null ? 0 : actual.fallidos()) + 1;
            return fallidos >= MAX_INTENTOS
                    ? new Estado(fallidos, Instant.now().plus(BLOQUEO))
                    : new Estado(fallidos, null);
        });
    }

    public void exitoso(String email) {
        intentos.remove(email);
    }
}
