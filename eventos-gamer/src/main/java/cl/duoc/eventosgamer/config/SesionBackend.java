package cl.duoc.eventosgamer.config;

import java.io.Serializable;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

// Datos de la sesión del usuario autenticado contra la API. Viven en la sesión HTTP del servidor:
// el token JWT nunca llega al navegador (ni en cookies legibles ni en localStorage).
public record SesionBackend(String token, String nombre) implements Serializable {

    public static Optional<SesionBackend> actual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getDetails() instanceof SesionBackend s ? Optional.of(s) : Optional.empty();
    }

    // El JWT nunca se muestra al convertir la sesión a texto (por ejemplo, si quedara en un log).
    @Override
    public String toString() {
        return "SesionBackend[token=***, nombre=" + nombre + "]";
    }

    public static String tokenActual() {
        return actual().map(SesionBackend::token)
                .orElseThrow(() -> new IllegalStateException("No hay una sesión autenticada"));
    }
}
