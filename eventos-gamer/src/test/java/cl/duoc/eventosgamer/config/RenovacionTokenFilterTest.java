package cl.duoc.eventosgamer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;

import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.BackendClient;
import cl.duoc.eventosgamer.backend.BackendException;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("RenovacionTokenFilter: renovación del JWT antes de que expire")
class RenovacionTokenFilterTest {

    private static final String EMAIL = "gamer1@eventosgamer.cl";
    private static final String TOKEN_ANTIGUO = "jwt-antiguo";
    private static final String TOKEN_NUEVO = "jwt-renovado";
    private static final Instant AHORA = Instant.parse("2026-12-20T15:00:00Z");

    private BackendClient backend;
    private SecurityContextRepository repositorio;
    private RenovacionTokenFilter filtro;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain cadena;

    @BeforeEach
    void preparar() {
        backend = mock(BackendClient.class);
        repositorio = mock(SecurityContextRepository.class);
        filtro = new RenovacionTokenFilter(backend, repositorio, Clock.fixed(AHORA, ZoneOffset.UTC));
        request = new MockHttpServletRequest("GET", "/eventos/1");
        response = new MockHttpServletResponse();
        cadena = new MockFilterChain();
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    // Deja en el contexto una sesión cuyo token vence en los segundos indicados (negativo: ya venció).
    private static Authentication sesionQueVenceEn(long segundos) {
        var auth = new UsernamePasswordAuthenticationToken(EMAIL, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        auth.setDetails(new SesionBackend(TOKEN_ANTIGUO, "Camila Rojas", AHORA.plusSeconds(segundos)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        return auth;
    }

    private static LoginResponse renovado(String... roles) {
        return new LoginResponse(TOKEN_NUEVO, "Bearer", 900, EMAIL, "Camila Rojas", List.of(roles));
    }

    @Test
    @DisplayName("A menos de 5 minutos del vencimiento pide un token nuevo, reemplaza la sesión y la guarda")
    void renuevaCercaDelVencimiento() throws Exception {
        // Arrange
        sesionQueVenceEn(120);
        when(backend.renovar(TOKEN_ANTIGUO)).thenReturn(renovado("USER"));

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        Authentication actual = SecurityContextHolder.getContext().getAuthentication();
        assertThat(actual.getName()).isEqualTo(EMAIL);
        assertThat(actual.getCredentials()).isNull();
        assertThat(actual.getDetails()).isEqualTo(new SesionBackend(TOKEN_NUEVO, "Camila Rojas", AHORA.plusSeconds(900)));
        ArgumentCaptor<SecurityContext> guardado = ArgumentCaptor.forClass(SecurityContext.class);
        verify(repositorio).saveContext(guardado.capture(), any(), any());
        assertThat(guardado.getValue().getAuthentication()).isSameAs(actual);
        assertThat(cadena.getRequest()).isSameAs(request);
    }

    @Test
    @DisplayName("Justo en el margen de 5 minutos también se renueva")
    void renuevaJustoEnElMargen() throws Exception {
        // Arrange
        sesionQueVenceEn(RenovacionTokenFilter.MARGEN.toSeconds());
        when(backend.renovar(TOKEN_ANTIGUO)).thenReturn(renovado("USER"));

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        verify(backend).renovar(TOKEN_ANTIGUO);
        assertThat(SesionBackend.tokenActual()).isEqualTo(TOKEN_NUEVO);
    }

    // Mínimo privilegio: si un administrador cambió el rol de la cuenta, la sesión renovada usa los roles
    // que entrega la API en ese momento, no los que tenía al iniciar sesión.
    @Test
    @DisplayName("Mínimo privilegio: la sesión renovada toma los roles actuales que entrega la API")
    void laSesionRenovadaUsaLosRolesNuevos() throws Exception {
        // Arrange
        sesionQueVenceEn(60);
        when(backend.renovar(TOKEN_ANTIGUO)).thenReturn(renovado("EMPRESA"));

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_EMPRESA");
    }

    @ParameterizedTest(name = "vence en {0} s")
    @ValueSource(longs = {301, 1800, 0, -60})
    @DisplayName("Lejos del vencimiento o con el token ya vencido no se renueva y la sesión no cambia")
    void noRenuevaFueraDelMargen(long segundos) throws Exception {
        // Arrange
        Authentication original = sesionQueVenceEn(segundos);

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        verifyNoInteractions(backend, repositorio);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(original);
        assertThat(cadena.getRequest()).isSameAs(request);
    }

    @Test
    @DisplayName("Sin sesión (visitante anónimo) solo continúa con la cadena")
    void sinSesionSoloContinua() throws Exception {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        verifyNoInteractions(backend, repositorio);
        assertThat(cadena.getRequest()).isSameAs(request);
    }

    @Test
    @DisplayName("Una autenticación sin datos de la API no se renueva")
    void autenticacionSinSesionDeLaApi() throws Exception {
        // Arrange
        var auth = new UsernamePasswordAuthenticationToken(EMAIL, null, List.of());
        auth.setDetails("detalles de otro tipo");
        SecurityContextHolder.getContext().setAuthentication(auth);

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        verify(backend, never()).renovar(anyString());
        assertThat(cadena.getRequest()).isSameAs(request);
    }

    // Si la API rechaza la renovación (token revocado o API caída) no se corta la navegación: la petición
    // sigue y, si el token ya no sirve, la siguiente llamada a la API responde 401 y se pide iniciar sesión.
    @ParameterizedTest(name = "HTTP {0}")
    @ValueSource(ints = {401, 503})
    @DisplayName("Si la renovación falla, se registra un aviso sin el token y la petición continúa")
    void fallaDeRenovacionSeRegistraYContinua(int status, CapturedOutput salida) throws Exception {
        // Arrange
        Authentication original = sesionQueVenceEn(60);
        when(backend.renovar(TOKEN_ANTIGUO)).thenThrow(new BackendException(status, "rechazado"));

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(original);
        verify(repositorio, never()).saveContext(any(), any(), any());
        assertThat(cadena.getRequest()).isSameAs(request);
        assertThat(salida.getAll()).contains("No se pudo renovar el token de " + EMAIL + ": " + status)
                .doesNotContain(TOKEN_ANTIGUO);
    }

    // Privacidad: el log deja constancia de la renovación, pero nunca imprime el JWT antiguo ni el nuevo.
    @Test
    @DisplayName("Privacidad: la renovación queda en el log sin imprimir ningún token")
    void renovacionSeRegistraSinTokens(CapturedOutput salida) throws Exception {
        // Arrange
        sesionQueVenceEn(60);
        when(backend.renovar(TOKEN_ANTIGUO)).thenReturn(renovado("USER"));

        // Act
        filtro.doFilter(request, response, cadena);

        // Assert
        assertThat(salida.getAll()).contains("Token renovado para " + EMAIL)
                .doesNotContain(TOKEN_ANTIGUO).doesNotContain(TOKEN_NUEVO);
    }
}
