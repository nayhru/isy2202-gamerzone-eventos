package cl.duoc.eventosgamer.api.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.web.firewall.HttpStatusRequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.CrossOriginEmbedderPolicyHeaderWriter;
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                                   ListaRevocacion revocados) throws Exception {
        JwtAuthFilter jwtAuthFilter = new JwtAuthFilter(jwtService, revocados);
        http
                // Corrección SonarQube java:S4502 (CWE-352): la protección CSRF queda activa para todo POST/PUT.
                // Como la API no guarda sesión, se usa el patrón "double submit cookie" (OWASP): el cliente envía
                // el mismo valor aleatorio en la cookie XSRF-TOKEN y en el header X-XSRF-TOKEN. Un sitio externo
                // no puede leer ni fijar esa cookie ni agregar headers propios, así que no puede falsificar la petición.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(new CookieCsrfTokenRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro", "/api/auth/registro-empresa").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/eventos", "/api/eventos/inicio", "/api/eventos/filtros").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/publicidad", "/api/publicidad/eventos/*").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // EFT: el portal de empresas solo lo usan cuentas con rol EMPRESA.
                        .requestMatchers("/api/empresa/**").hasRole("EMPRESA")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> escribirError(res, HttpStatus.UNAUTHORIZED, "Token ausente, inválido o expirado"))
                        .accessDeniedHandler((req, res, ex) -> escribirError(res, HttpStatus.FORBIDDEN, "No tienes permisos para este recurso")))
                .headers(h -> h
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                        // Corrección ZAP (CWE-693): impide que otros sitios carguen las respuestas de la API
                        .crossOriginResourcePolicy(c -> c.policy(CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy.SAME_ORIGIN))
                        .crossOriginEmbedderPolicy(c -> c.policy(CrossOriginEmbedderPolicyHeaderWriter.CrossOriginEmbedderPolicy.REQUIRE_CORP))
                        .crossOriginOpenerPolicy(c -> c.policy(CrossOriginOpenerPolicyHeaderWriter.CrossOriginOpenerPolicy.SAME_ORIGIN))
                        .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // Corrección ZAP (Proxy Disclosure): solo se aceptan los métodos HTTP que usa la API;
    // OPTIONS, TRACE, TRACK, PATCH, DELETE, etc. se rechazan antes de llegar a la aplicación.
    @Bean
    public WebSecurityCustomizer firewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowedHttpMethods(List.of("GET", "POST", "PUT", "HEAD"));
        return web -> web.httpFirewall(firewall)
                .requestRejectedHandler(new HttpStatusRequestRejectedHandler(HttpStatus.METHOD_NOT_ALLOWED.value()));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static void escribirError(HttpServletResponse res, HttpStatus status, String mensaje) throws java.io.IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"status\":" + status.value() + ",\"error\":\"" + status.getReasonPhrase()
                + "\",\"mensaje\":\"" + mensaje + "\"}");
    }
}
