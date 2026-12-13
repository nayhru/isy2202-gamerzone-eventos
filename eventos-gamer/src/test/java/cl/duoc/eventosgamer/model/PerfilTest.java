package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("Perfil: formulario del perfil gamer")
class PerfilTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        fabrica.close();
    }

    private static Perfil perfilValido() {
        Perfil p = new Perfil();
        p.setNombreUsuario("Neo_Gamer01");
        p.setAvatar("dragon");
        p.setJuegos(new ArrayList<>(List.of("Valorant", "Minecraft")));
        return p;
    }

    private static Set<String> camposConError(Perfil p) {
        return validador.validate(p).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Un perfil nuevo parte sin juegos y sin notificaciones")
    void perfilNuevoTieneValoresPorDefecto() {
        // Arrange
        Perfil p = new Perfil();

        // Act
        List<String> juegos = p.getJuegos();

        // Assert
        assertThat(juegos).isEmpty();
        assertThat(p.getNombreUsuario()).isNull();
        assertThat(p.getAvatar()).isNull();
        assertThat(p.isNotificarCorreo()).isFalse();
        assertThat(p.isNotificarNuevosEventos()).isFalse();
        assertThat(p.isNotificarRecordatorios()).isFalse();
    }

    @Test
    @DisplayName("Los getters devuelven lo asignado y un perfil completo es válido")
    void perfilValidoConservaSusDatos() {
        // Arrange
        Perfil p = perfilValido();
        p.setNotificarCorreo(true);
        p.setNotificarNuevosEventos(true);
        p.setNotificarRecordatorios(true);

        // Act
        Set<String> errores = camposConError(p);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(p.getNombreUsuario()).isEqualTo("Neo_Gamer01");
        assertThat(p.getAvatar()).isEqualTo("dragon");
        assertThat(p.getJuegos()).containsExactly("Valorant", "Minecraft");
        assertThat(p.isNotificarCorreo()).isTrue();
        assertThat(p.isNotificarNuevosEventos()).isTrue();
        assertThat(p.isNotificarRecordatorios()).isTrue();
    }

    @Test
    @DisplayName("Asignar juegos nulos deja una lista vacía (sin NullPointerException)")
    void juegosNulosQuedanComoListaVacia() {
        // Arrange
        Perfil p = perfilValido();

        // Act
        p.setJuegos(null);

        // Assert
        assertThat(p.getJuegos()).isNotNull().isEmpty();
    }

    @ParameterizedTest(name = "rechaza el gamertag \"{0}\"")
    @ValueSource(strings = {"ab", "nombre con espacios", "<script>", "un_gamertag_demasiado_largo"})
    @DisplayName("El gamertag solo acepta 3 a 20 letras, números o guion bajo")
    void gamertagInvalidoEsRechazado(String gamertag) {
        // Arrange
        Perfil p = perfilValido();
        p.setNombreUsuario(gamertag);

        // Act
        Set<String> errores = camposConError(p);

        // Assert
        assertThat(errores).contains("nombreUsuario");
    }

    @Test
    @DisplayName("No se pueden elegir más de 10 juegos ni dejar el avatar vacío")
    void demasiadosJuegosYAvatarVacio() {
        // Arrange
        Perfil p = perfilValido();
        p.setAvatar(" ");
        p.setJuegos(new ArrayList<>(Catalogos.JUEGOS.subList(0, 11)));

        // Act
        Set<String> errores = camposConError(p);

        // Assert
        assertThat(errores).containsExactlyInAnyOrder("avatar", "juegos");
    }
}
