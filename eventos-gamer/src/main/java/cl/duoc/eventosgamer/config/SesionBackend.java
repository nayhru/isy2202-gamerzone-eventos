package cl.duoc.eventosgamer.config;

import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;

// Datos de la sesión del usuario autenticado contra la API. Viven en la sesión HTTP del servidor:
// el token JWT nunca llega al navegador (ni en cookies legibles ni en localStorage), lo que evita
// que un script o una extensión lo robe (token hijacking).
public record SesionBackend(String token, String nombre, Instant expira) implements Serializable {

    // Sesión sin fecha de expiración conocida: nunca se renueva por adelantado.
    public SesionBackend(String token, String nombre) {
        this(token, nombre, Instant.MAX);
    }

    public static SesionBackend de(LoginResponse login, Instant ahora) {
        return new SesionBackend(login.token(), login.nombre(), ahora.plusSeconds(login.expiraEnSegundos()));
    }

    public static Optional<SesionBackend> actual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getDetails() instanceof SesionBackend s ? Optional.of(s) : Optional.empty();
    }

    // El token se renueva cuando le queda menos que el margen indicado (y todavía no expira).
    public boolean porExpirar(Instant ahora, Duration margen) {
        return ahora.isBefore(expira) && !ahora.plus(margen).isBefore(expira);
    }

    // El JWT nunca se muestra al convertir la sesión a texto (por ejemplo, si quedara en un log).
    @Override
    public String toString() {
        return "SesionBackend[token=***, nombre=" + nombre + ", expira=" + expira + "]";
    }

    public static String tokenActual() {
        return actual().map(SesionBackend::token)
                .orElseThrow(() -> new IllegalStateException("No hay una sesión autenticada"));
    }
}
