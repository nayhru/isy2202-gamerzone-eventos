package cl.duoc.eventosgamer.config;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// EFT: renovación del JWT. Si al token de la sesión le quedan menos de 5 minutos, se pide uno nuevo a la API
// (que revoca el anterior) y se guarda en la sesión. Así el usuario activo no pierde la sesión y cada token
// vive poco tiempo. Se crea en SecurityConfig (no como @Component) para que corra solo dentro de Spring Security.
public class RenovacionTokenFilter extends OncePerRequestFilter {

    static final Duration MARGEN = Duration.ofMinutes(5);
    private static final Logger log = LoggerFactory.getLogger(RenovacionTokenFilter.class);

    private final BackendClient backend;
    private final SecurityContextRepository repositorio;
    private final Clock reloj;

    public RenovacionTokenFilter(BackendClient backend, SecurityContextRepository repositorio, Clock reloj) {
        this.backend = backend;
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Instant ahora = reloj.instant();
        if (auth != null && auth.getDetails() instanceof SesionBackend sesion && sesion.porExpirar(ahora, MARGEN)) {
            try {
                LoginResponse nuevo = backend.renovar(sesion.token());
                var renovada = new UsernamePasswordAuthenticationToken(auth.getPrincipal(), null,
                        BackendAuthenticationProvider.roles(nuevo));
                renovada.setDetails(SesionBackend.de(nuevo, ahora));
                SecurityContext contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(renovada);
                SecurityContextHolder.setContext(contexto);
                repositorio.saveContext(contexto, request, response);
                log.info("Token renovado para {}", auth.getName());
            } catch (BackendException e) {
                // Si la API rechaza la renovación, la siguiente llamada recibirá 401 y se pedirá iniciar sesión.
                log.warn("No se pudo renovar el token de {}: {}", auth.getName(), e.getStatus());
            }
        }
        chain.doFilter(request, response);
    }
}
