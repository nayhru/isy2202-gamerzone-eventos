package cl.duoc.eventosgamer.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

@DisplayName("LoginAttemptService: bloqueo temporal por intentos fallidos")
class LoginAttemptServiceTest {

    private final LoginAttemptService servicio = new LoginAttemptService();

    private void fallar(String email, int veces) {
        for (int i = 0; i < veces; i++) {
            servicio.fallido(email);
        }
    }

    @Test
    @DisplayName("Cuatro intentos fallidos no bloquean; el quinto sí")
    void quintoIntentoBloquea() {
        // Arrange
        String email = "gamer@correo.cl";

        // Act
        fallar(email, LoginAttemptService.MAX_INTENTOS - 1);
        boolean antes = servicio.bloqueado(email);
        servicio.fallido(email);
        boolean despues = servicio.bloqueado(email);

        // Assert
        assertThat(antes).isFalse();
        assertThat(despues).isTrue();
        assertThat(LoginAttemptService.BLOQUEO).hasMinutes(15);
    }

    @Test
    @DisplayName("Un login exitoso reinicia el contador")
    void exitosoReinicia() {
        // Arrange
        String email = "gamer@correo.cl";
        fallar(email, 4);

        // Act
        servicio.exitoso(email);
        servicio.fallido(email);

        // Assert
        assertThat(servicio.bloqueado(email)).isFalse();
        assertThat(servicio.bloqueado("desconocido@correo.cl")).isFalse();
    }

    @Test
    @DisplayName("Cuando la ventana de bloqueo vence, la cuenta vuelve a aceptar intentos y el contador parte de cero")
    void bloqueoVencido() throws Exception {
        // Arrange: se simula un bloqueo que venció hace un minuto
        String email = "gamer@correo.cl";
        Class<?> estado = Class.forName(LoginAttemptService.class.getName() + "$Estado");
        Constructor<?> ctor = estado.getDeclaredConstructor(int.class, Instant.class);
        ctor.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, Object> intentos = (Map<String, Object>) ReflectionTestUtils.getField(servicio, "intentos");
        intentos.put(email, ctor.newInstance(5, Instant.now().minusSeconds(60)));

        // Act
        boolean bloqueadoAlVencer = servicio.bloqueado(email);
        servicio.fallido(email);

        // Assert
        assertThat(bloqueadoAlVencer).isFalse();
        assertThat(servicio.bloqueado(email)).isFalse();
    }

    // Ética / trato igualitario: el bloqueo depende solo del correo, no del rol ni de quién sea la persona.
    // Una cuenta de administrador no tiene más intentos que una de usuario.
    @Nested
    @DisplayName("Trato igualitario: el bloqueo aplica igual a todas las cuentas")
    class TratoIgualitario {

        @ParameterizedTest(name = "La cuenta {0} se bloquea tras 5 intentos")
        @ValueSource(strings = {"admin@eventosgamer.cl", "gamer1@eventosgamer.cl", "maria.ñancupil@correo.cl"})
        @DisplayName("Cuentas de admin y de usuario se bloquean con el mismo número de intentos")
        void mismoLimiteParaTodos(String email) {
            // Arrange - Act
            fallar(email, LoginAttemptService.MAX_INTENTOS);

            // Assert
            assertThat(servicio.bloqueado(email)).isTrue();
        }

        @Test
        @DisplayName("El bloqueo de una cuenta no afecta a otras")
        void bloqueoIndependiente() {
            // Arrange
            fallar("admin@eventosgamer.cl", LoginAttemptService.MAX_INTENTOS);

            // Act
            boolean otra = servicio.bloqueado("gamer1@eventosgamer.cl");

            // Assert
            assertThat(otra).isFalse();
        }
    }
}
