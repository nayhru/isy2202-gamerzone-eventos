package cl.duoc.eventosgamer.api.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Se instancia en SecurityConfig (no como @Component) para que corra solo dentro de la cadena de seguridad.
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final ListaRevocacion revocados;

    public JwtAuthFilter(JwtService jwtService, ListaRevocacion revocados) {
        this.jwtService = jwtService;
        this.revocados = revocados;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(PREFIJO)) {
            // Un token revocado (sesión cerrada o ya renovado) se trata igual que uno inválido: no autentica.
            jwtService.validar(header.substring(PREFIJO.length()))
                    .filter(claims -> !revocados.revocado(claims.getId()))
                    .ifPresent(claims -> {
                List<?> roles = claims.get("roles", List.class);
                List<SimpleGrantedAuthority> authorities = roles == null ? List.of()
                        : roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
                var auth = new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities);
                // Los claims quedan disponibles para renovar o revocar este mismo token.
                auth.setDetails(claims);
                SecurityContextHolder.getContext().setAuthentication(auth);
            });
        }
        chain.doFilter(request, response);
    }
}
