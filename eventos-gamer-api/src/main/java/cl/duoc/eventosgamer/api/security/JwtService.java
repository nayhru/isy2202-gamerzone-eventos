package cl.duoc.eventosgamer.api.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final String ISSUER = "eventos-gamer-api";
    // Claim con el instante del login original: se conserva al renovar para limitar la duración total de la sesión.
    public static final String CLAIM_INICIO = "inicio";

    private final SecretKey key;
    private final Duration expiracion;

    // El secreto llega por variable de entorno; nunca queda escrito en el código.
    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${app.jwt.expiracion-minutos:30}") long minutos) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 32 bytes para HS256");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expiracion = Duration.ofMinutes(minutos);
    }

    public String generar(String email, String nombre, List<String> roles) {
        return generar(email, nombre, roles, Instant.now());
    }

    // Cada token lleva un identificador único (jti) para poder revocarlo al cerrar sesión o al renovarlo.
    public String generar(String email, String nombre, List<String> roles, Instant inicioSesion) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .subject(email)
                .claim(CLAIM_INICIO, inicioSesion.getEpochSecond())
                .claim("nombre", nombre)
                .claim("roles", roles)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(expiracion)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public long expiracionEnSegundos() {
        return expiracion.toSeconds();
    }

    // Devuelve los claims solo si la firma, el emisor y la expiración son válidos.
    public Optional<Claims> validar(String token) {
        try {
            return Optional.of(Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
