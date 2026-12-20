package cl.duoc.eventosgamer.config;

import java.time.Clock;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.header.writers.CrossOriginEmbedderPolicyHeaderWriter.CrossOriginEmbedderPolicy;
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter.CrossOriginOpenerPolicy;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

import cl.duoc.eventosgamer.backend.BackendClient;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Rutas accesibles sin iniciar sesión; todo lo demás exige autenticación.
    // "/eventos" (búsqueda) es pública; "/eventos/{id}" (detalle) es privada.
    private static final String[] RUTAS_PUBLICAS = {
            "/", "/home", "/recetas", "/eventos", "/registro", "/registro/empresa", "/login", "/error", "/css/**", "/img/**", "/favicon.ico"
    };

    // Corrección ZAP (Proxy Disclosure): solo se aceptan GET, POST y HEAD; OPTIONS, TRACE, TRACK
    // y demás métodos se rechazan con 405 antes de llegar a la aplicación, sin revelar qué acepta el servidor.
    @Bean
    public WebSecurityCustomizer firewall() {
        // EFT: ver RechazoFirewall (rutas con espacios y rechazo sin cuerpo, Bypassing 403 y Proxy Disclosure)
        List<String> metodos = List.of("GET", "POST", "HEAD");
        return web -> web.httpFirewall(RechazoFirewall.firewall(metodos))
                .requestRejectedHandler(RechazoFirewall.manejador(metodos));
    }

    @Bean
    public AuthenticationManager authenticationManager(BackendAuthenticationProvider provider) {
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, BackendClient backend,
                                                   CierreSesionBackend cierreSesion) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(RUTAS_PUBLICAS).permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // EFT: portal de empresas
                        .requestMatchers("/empresa/**").hasRole("EMPRESA")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/eventos")
                        .failureHandler((req, res, ex) -> res.sendRedirect(req.getContextPath()
                                + (ex instanceof LockedException ? "/login?bloqueado" : "/login?error")))
                        .permitAll())
                // EFT: un token CSRF ausente o vencido devuelve al login con aviso (ver RechazoCsrf)
                .exceptionHandling(e -> e.accessDeniedHandler(new RechazoCsrf()))
                .logout(logout -> logout
                        .addLogoutHandler(cierreSesion)
                        .logoutSuccessUrl("/login?logout")
                        .deleteCookies("JSESSIONID")
                        .permitAll())
                .sessionManagement(s -> s
                        .sessionFixation(f -> f.changeSessionId())
                        .maximumSessions(3))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
                                        + "object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'"))
                        .referrerPolicy(r -> r.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .permissionsPolicyHeader(p -> p.policy("camera=(), microphone=(), geolocation=()"))
                        // Corrección ZAP (CWE-693): aislamiento entre orígenes (Spectre y carga desde otros sitios)
                        .crossOriginEmbedderPolicy(c -> c.policy(CrossOriginEmbedderPolicy.REQUIRE_CORP))
                        .crossOriginOpenerPolicy(c -> c.policy(CrossOriginOpenerPolicy.SAME_ORIGIN))
                        .crossOriginResourcePolicy(c -> c.policy(CrossOriginResourcePolicy.SAME_ORIGIN))
                        .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)))
                // EFT: renueva el JWT de la sesión antes de que expire (ver RenovacionTokenFilter).
                .addFilterBefore(new RenovacionTokenFilter(backend, new HttpSessionSecurityContextRepository(),
                        Clock.systemUTC()), AuthorizationFilter.class);

        return http.build();
    }
}
