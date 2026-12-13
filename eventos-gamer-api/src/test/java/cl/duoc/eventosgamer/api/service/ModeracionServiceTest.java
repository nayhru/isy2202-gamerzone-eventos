package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import cl.duoc.eventosgamer.api.service.ModeracionService.Categoria;
import cl.duoc.eventosgamer.api.service.ModeracionService.Resultado;

@DisplayName("ModeracionService: filtro automático de comentarios ofensivos o ilegales")
class ModeracionServiceTest {

    private final ModeracionService moderacion = new ModeracionService();

    // Sesgo: un filtro por subcadenas bloquea palabras legítimas que "contienen" una grosería
    // (el clásico problema de Scunthorpe). Estas pruebas verifican que se compara por palabra completa.
    @Nested
    @DisplayName("Sesgo: no bloquea palabras legítimas (falsos positivos)")
    class FalsosPositivos {

        @ParameterizedTest(name = "Se permite: \"{0}\"")
        @ValueSource(strings = {
                "Me compré una computadora nueva para el torneo",
                "La disputa por el primer lugar estuvo reñida",
                "Ese equipo tiene muy buena reputación",
                "El evento en Puerto Montt estuvo increíble",
                "Viajamos desde Culiacán para jugar",
                "Hay jugadores de Sudáfrica en la final",
                "Disputamos la final con todo",
                "Voy a matar al jefe final en la partida de hoy",
                "Ganamos 3 a 1 en la copa 2026",
                "El torneo de Valorant parte a las 18:00",
                // Regresión: este falso positivo lo detectaron estas pruebas y se corrigió en el filtro.
                "El torneo fue retrasado una hora por la lluvia"})
        @DisplayName("Textos normales con fragmentos parecidos a groserías se publican")
        void textosLegitimosSePublican(String texto) {
            // Arrange - Act
            Resultado r = moderacion.revisar(texto);

            // Assert
            assertThat(r.permitido()).isTrue();
            assertThat(r.categoria()).isNull();
            assertThat(r.mensaje()).isEmpty();
        }
    }

    // Sesgo cultural: expresiones coloquiales chilenas que no son insultos por sí mismas
    // no deben castigar a quien escribe en su variante del español.
    @Nested
    @DisplayName("Sesgo cultural: respeta el habla coloquial chilena")
    class HablaChilena {

        @ParameterizedTest(name = "Se permite: \"{0}\"")
        @ValueSource(strings = {"Qué buena la final, weón", "WEÓN, ganamos", "Oye huevón, ¿vamos al torneo?",
                "weoooón qué partida", "Gracias weona por el pase", "Cachai que mañana es la LAN"})
        @DisplayName("weón, huevón y similares no se bloquean")
        void coloquialismosPermitidos(String texto) {
            // Arrange - Act
            boolean permitido = moderacion.revisar(texto).permitido();

            // Assert
            assertThat(permitido).isTrue();
        }
    }

    // Equidad: el filtro no debe depender de cómo escribe cada persona (mayúsculas, tildes,
    // letras repetidas o números en vez de letras). Así no se castiga más a quien escribe "bien".
    @Nested
    @DisplayName("Equidad: detecta la misma palabra escrita de distintas formas")
    class Evasiones {

        @ParameterizedTest(name = "\"{0}\" se bloquea como {1}")
        @CsvSource(delimiter = '|', value = {
                "eres una puta                 | LENGUAJE_OFENSIVO",
                "PUTA                          | LENGUAJE_OFENSIVO",
                "PUUUUTA                       | LENGUAJE_OFENSIVO",
                "p.u.t.4                       | LENGUAJE_OFENSIVO",
                "p u t a                       | LENGUAJE_OFENSIVO",
                "put@                          | LENGUAJE_OFENSIVO",
                "1mb3cil                       | LENGUAJE_OFENSIVO",
                "IMBÉCIL                       | LENGUAJE_OFENSIVO",
                "Imbécil el que organizó esto  | LENGUAJE_OFENSIVO",
                "m13rd4 de torneo              | LENGUAJE_OFENSIVO",
                "conchetumare                  | LENGUAJE_OFENSIVO",
                "CTM                           | LENGUAJE_OFENSIVO",
                "culiao                        | LENGUAJE_OFENSIVO",
                "hijo de puta                  | LENGUAJE_OFENSIVO",
                "maricón                       | DISCURSO_DE_ODIO",
                "m@ric0n                       | DISCURSO_DE_ODIO",
                "fuera de aquí $udaca          | DISCURSO_DE_ODIO"})
        void bloqueaVariantes(String texto, Categoria esperada) {
            // Arrange - Act
            Resultado r = moderacion.revisar(texto);

            // Assert
            assertThat(r.permitido()).isFalse();
            assertThat(r.categoria()).isEqualTo(esperada);
        }
    }

    @Nested
    @DisplayName("Frases: amenazas y contenido ilegal")
    class Frases {

        @ParameterizedTest(name = "\"{0}\" se bloquea como {1}")
        @CsvSource(delimiter = '|', value = {
                "te voy a matar                       | AMENAZA",
                "Te voy a mataaar mañana              | AMENAZA",
                "Los voy a matar a todos              | AMENAZA",
                "vendo droga barata                   | CONTENIDO_ILEGAL",
                "Vendo cocaína por interno            | CONTENIDO_ILEGAL",
                "vendo marihuana                      | CONTENIDO_ILEGAL",
                "Tengo cuentas robadas de Fortnite    | CONTENIDO_ILEGAL",
                "tarjetas clonadas a buen precio      | CONTENIDO_ILEGAL",
                "VENDO CHEATS para Valorant           | CONTENIDO_ILEGAL"})
        void bloqueaFrases(String texto, Categoria esperada) {
            // Arrange - Act
            Resultado r = moderacion.revisar(texto);

            // Assert
            assertThat(r.permitido()).isFalse();
            assertThat(r.categoria()).isEqualTo(esperada);
            assertThat(moderacion.categoria(texto)).contains(esperada);
        }
    }

    // Ética: el mensaje informa la categoría de la norma infringida, sin acusar ni repetir el texto ofensivo.
    @Nested
    @DisplayName("Ética: mensaje al usuario")
    class Mensaje {

        @Test
        @DisplayName("El mensaje indica la categoría y no repite el texto ofensivo")
        void mensajeNoRepiteTexto() {
            // Arrange
            String texto = "eres un imbécil";

            // Act
            String mensaje = moderacion.revisar(texto).mensaje();

            // Assert
            assertThat(mensaje).contains("normas de la comunidad").contains("lenguaje ofensivo")
                    .doesNotContainIgnoringCase("imbécil").doesNotContainIgnoringCase("imbecil");
        }

        @Test
        @DisplayName("Cada categoría tiene una descripción comprensible")
        void descripcionesDeCategoria() {
            // Arrange - Act - Assert
            assertThat(Categoria.LENGUAJE_OFENSIVO.getDescripcion()).isEqualTo("lenguaje ofensivo");
            assertThat(Categoria.DISCURSO_DE_ODIO.getDescripcion()).contains("discriminación");
            assertThat(Categoria.AMENAZA.getDescripcion()).contains("violencia");
            assertThat(Categoria.CONTENIDO_ILEGAL.getDescripcion()).isEqualTo("contenido ilegal");
            assertThat(Categoria.valueOf("AMENAZA")).isEqualTo(Categoria.AMENAZA);
        }
    }

    @Nested
    @DisplayName("Casos límite")
    class CasosLimite {

        @ParameterizedTest(name = "Texto vacío o nulo: [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\n\t"})
        @DisplayName("Un texto nulo o en blanco no se bloquea")
        void nuloOVacioPermitido(String texto) {
            // Arrange - Act
            Resultado r = moderacion.revisar(texto);

            // Assert
            assertThat(r.permitido()).isTrue();
            assertThat(moderacion.categoria(texto)).isEmpty();
        }

        @Test
        @DisplayName("palabras normaliza tildes, mayúsculas, l33t y une letras sueltas")
        void normalizacion() {
            // Arrange
            String texto = "¡HÓLA, p.u.t.4 G4M3R!";

            // Act
            var palabras = ModeracionService.palabras(texto);

            // Assert
            assertThat(palabras).containsExactly("hola", "puta", "gamer");
        }

        @Test
        @DisplayName("sinRepetidas colapsa letras repetidas consecutivas")
        void sinRepetidas() {
            // Arrange - Act - Assert
            assertThat(ModeracionService.sinRepetidas("puuuutaaa")).isEqualTo("puta");
            assertThat(ModeracionService.sinRepetidas("")).isEmpty();
            assertThat(Resultado.aceptado()).isEqualTo(new Resultado(true, null));
        }
    }
}
