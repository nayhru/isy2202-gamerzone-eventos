package cl.duoc.eventosgamer.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Destino: enlaces para compartir un evento")
class DestinoTest {

    private static final String TEXTO = "Te invito a este evento gamer";
    private static final String URL = "https://localhost:8443/eventos/7";

    @Test
    @DisplayName("Compartir en el sitio no genera enlace externo")
    void sitioNoGeneraEnlace() {
        // Arrange
        Destino destino = Destino.SITIO;

        // Act
        String enlace = destino.enlace(TEXTO, URL);

        // Assert
        assertThat(enlace).isNull();
        assertThat(destino.esRedSocial()).isFalse();
        assertThat(destino.getEtiqueta()).isEqualTo("GamerZone");
    }

    @Test
    @DisplayName("X recibe el texto y la URL codificados")
    void xCodificaTextoYUrl() {
        // Arrange
        Destino destino = Destino.X;

        // Act
        String enlace = destino.enlace(TEXTO, URL);

        // Assert
        assertThat(destino.esRedSocial()).isTrue();
        assertThat(enlace).isEqualTo("https://x.com/intent/post?text=Te+invito+a+este+evento+gamer"
                + "&url=https%3A%2F%2Flocalhost%3A8443%2Feventos%2F7");
    }

    @Test
    @DisplayName("Facebook solo usa la URL del evento")
    void facebookSoloUsaLaUrl() {
        // Arrange
        Destino destino = Destino.FACEBOOK;

        // Act
        String enlace = destino.enlace(TEXTO, URL);

        // Assert
        assertThat(enlace).isEqualTo("https://www.facebook.com/sharer/sharer.php?u=https%3A%2F%2Flocalhost%3A8443%2Feventos%2F7");
        assertThat(destino.getEtiqueta()).isEqualTo("Facebook");
    }

    @Test
    @DisplayName("WhatsApp une texto y URL con un espacio codificado")
    void whatsappUneTextoYUrl() {
        // Arrange
        Destino destino = Destino.WHATSAPP;

        // Act
        String enlace = destino.enlace("Vamos", URL);

        // Assert
        assertThat(enlace).isEqualTo("https://wa.me/?text=Vamos%20https%3A%2F%2Flocalhost%3A8443%2Feventos%2F7");
    }

    @Test
    @DisplayName("Un texto con parámetros extra no puede cambiar el destino del enlace (sin open redirect)")
    void textoMaliciosoQuedaCodificado() {
        // Arrange
        String textoMalicioso = "hola&url=https://sitio-malicioso.example/<script>";

        // Act
        String enlace = Destino.X.enlace(textoMalicioso, URL);

        // Assert
        assertThat(enlace).startsWith("https://x.com/intent/post?text=")
                .doesNotContain("sitio-malicioso.example/")
                .doesNotContain("<script>")
                .contains("hola%26url%3Dhttps%3A%2F%2Fsitio-malicioso.example%2F%3Cscript%3E");
    }
}
