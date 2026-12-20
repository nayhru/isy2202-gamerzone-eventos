package cl.duoc.eventosgamer.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ListaRevocacion: tokens revocados antes de expirar")
class ListaRevocacionTest {

    private static final Instant T0 = Instant.parse("2026-12-20T12:00:00Z");

    // Reloj que se puede adelantar a mano para simular el paso del tiempo.
    private static final class RelojManual extends Clock {
        private Instant ahora = T0;

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }

    private final RelojManual reloj = new RelojManual();
    private final ListaRevocacion lista = new ListaRevocacion(reloj);

    @Test
    @DisplayName("Un token revocado queda marcado; uno distinto sigue siendo válido")
    void revocaPorIdentificador() {
        // Arrange
        Instant expira = T0.plus(Duration.ofMinutes(30));

        // Act
        lista.revocar("jti-1", expira);

        // Assert
        assertThat(lista.revocado("jti-1")).isTrue();
        assertThat(lista.revocado("jti-2")).isFalse();
        assertThat(lista.tamano()).isEqualTo(1);
    }

    @Test
    @DisplayName("Un token sin identificador (jti) se considera revocado: no se puede revocar, así que no se acepta")
    void sinJtiSeRechaza() {
        // Arrange - Act
        boolean revocado = lista.revocado(null);

        // Assert
        assertThat(revocado).isTrue();
    }

    @Test
    @DisplayName("No se guardan entradas sin jti, sin expiración o ya expiradas")
    void noGuardaEntradasInutiles() {
        // Arrange
        Instant futuro = T0.plusSeconds(60);

        // Act
        lista.revocar(null, futuro);
        lista.revocar("sin-expiracion", null);
        lista.revocar("vencido", T0.minusSeconds(1));
        lista.revocar("vence-justo-ahora", T0);

        // Assert
        assertThat(lista.tamano()).isZero();
        assertThat(lista.revocado("vencido")).isFalse();
    }

    @Test
    @DisplayName("Las entradas expiradas se purgan al revocar otro token, así la lista no crece sin límite")
    void purgaExpirados() {
        // Arrange
        lista.revocar("corto", T0.plus(Duration.ofMinutes(5)));
        lista.revocar("largo", T0.plus(Duration.ofMinutes(60)));
        reloj.avanzar(Duration.ofMinutes(10));

        // Act
        lista.revocar("nuevo", reloj.instant().plus(Duration.ofMinutes(30)));

        // Assert
        assertThat(lista.tamano()).isEqualTo(2);
        assertThat(lista.revocado("corto")).isFalse();
        assertThat(lista.revocado("largo")).isTrue();
        assertThat(lista.revocado("nuevo")).isTrue();
    }

    @Test
    @DisplayName("El constructor público usa el reloj del sistema")
    void constructorPorDefecto() {
        // Arrange
        ListaRevocacion porDefecto = new ListaRevocacion();

        // Act
        porDefecto.revocar("jti", Instant.now().plusSeconds(60));
        porDefecto.revocar("viejo", Instant.now().minusSeconds(60));

        // Assert
        assertThat(porDefecto.revocado("jti")).isTrue();
        assertThat(porDefecto.tamano()).isEqualTo(1);
    }
}
