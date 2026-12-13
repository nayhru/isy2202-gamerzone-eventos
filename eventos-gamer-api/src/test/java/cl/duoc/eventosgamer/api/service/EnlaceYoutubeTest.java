package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("EnlaceYoutube: extracción segura del id de un video")
class EnlaceYoutubeTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ, dQw4w9WgXcQ",
            "https://youtube.com/watch?t=10&v=dQw4w9WgXcQ, dQw4w9WgXcQ",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ, dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ, dQw4w9WgXcQ",
            "HTTPS://WWW.YOUTUBE.COM/shorts/abc_DEF-123, abc_DEF-123",
            "https://www.youtube.com/embed/dQw4w9WgXcQ, dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ, dQw4w9WgXcQ",
            "'  https://youtu.be/dQw4w9WgXcQ  ', dQw4w9WgXcQ"})
    @DisplayName("Acepta los formatos de enlace de YouTube con https")
    void aceptaEnlacesValidos(String url, String id) {
        // Arrange - Act
        var resultado = EnlaceYoutube.extraerId(url);

        // Assert
        assertThat(resultado).contains(id);
    }

    @ParameterizedTest(name = "Se rechaza: {0}")
    @ValueSource(strings = {
            "http://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "javascript:alert(1)",
            "https://evil.com/watch?v=dQw4w9WgXcQ",
            "https://youtube.com.evil.com/watch?v=dQw4w9WgXcQ",
            "https://user@www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/watch?v=corto",
            "https://www.youtube.com/watch?list=abc",
            "https://www.youtube.com/watch",
            "https://www.youtube.com/watch?=dQw4w9WgXcQ",
            "https://www.youtube.com/channel/dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgX<Q",
            "https://youtu.be/",
            "https:///sin-host",
            "no es una url con espacios ^"})
    @DisplayName("Rechaza esquemas peligrosos, dominios ajenos e ids inválidos")
    void rechazaEnlacesInvalidos(String url) {
        // Arrange - Act
        var resultado = EnlaceYoutube.extraerId(url);

        // Assert
        assertThat(resultado).isEmpty();
    }

    @Test
    @DisplayName("idValido exige exactamente 11 caracteres alfanuméricos, guion o guion bajo")
    void idValido() {
        // Arrange - Act - Assert
        assertThat(EnlaceYoutube.idValido("dQw4w9WgXcQ")).isTrue();
        assertThat(EnlaceYoutube.idValido("abc_DEF-123")).isTrue();
        assertThat(EnlaceYoutube.idValido(null)).isFalse();
        assertThat(EnlaceYoutube.idValido("abc")).isFalse();
        assertThat(EnlaceYoutube.idValido("abc def 123")).isFalse();
        assertThat(EnlaceYoutube.idValido("ñbcdefghijk")).isFalse();
    }
}
