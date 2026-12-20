package cl.duoc.eventosgamer.config;

import java.time.Instant;
import java.util.List;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;

// Autentica contra la API backend: si las credenciales son válidas, la API devuelve un JWT
// que se asocia a la sesión de este usuario (no a un componente compartido entre usuarios).
@Component
public class BackendAuthenticationProvider implements AuthenticationProvider {

    private final BackendClient backend;

    public BackendAuthenticationProvider(BackendClient backend) {
        this.backend = backend;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String email = authentication.getName();
        String password = String.valueOf(authentication.getCredentials());
        try {
            LoginResponse login = backend.login(email, password);
            var resultado = new UsernamePasswordAuthenticationToken(login.email(), null, roles(login));
            resultado.setDetails(SesionBackend.de(login, Instant.now()));
            return resultado;
        } catch (BackendException e) {
            if (e.getStatus() == 429) {
                throw new LockedException(e.getMessage());
            }
            if (e.getStatus() == 401 || e.getStatus() == 400) {
                throw new BadCredentialsException("Credenciales inválidas");
            }
            throw new AuthenticationServiceException(e.getMessage());
        }
    }

    static List<SimpleGrantedAuthority> roles(LoginResponse login) {
        return login.roles().stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
