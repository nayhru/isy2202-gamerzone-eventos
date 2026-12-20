package cl.duoc.eventosgamer.api.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Tokens JWT revocados antes de expirar (cierre de sesión o renovación). Se guarda solo el identificador
// del token (jti) hasta su expiración natural; después ya no hace falta porque el token deja de ser válido.
@Service
public class ListaRevocacion {

    private final Map<String, Instant> revocados = new ConcurrentHashMap<>();
    private final Clock reloj;

    @Autowired
    public ListaRevocacion() {
        this(Clock.systemUTC());
    }

    ListaRevocacion(Clock reloj) {
        this.reloj = reloj;
    }

    public void revocar(String jti, Instant expira) {
        limpiar();
        if (jti != null && expira != null && expira.isAfter(reloj.instant())) {
            revocados.put(jti, expira);
        }
    }

    public boolean revocado(String jti) {
        return jti == null || revocados.containsKey(jti);
    }

    int tamano() {
        return revocados.size();
    }

    private void limpiar() {
        Instant ahora = reloj.instant();
        revocados.values().removeIf(expira -> !expira.isAfter(ahora));
    }
}
