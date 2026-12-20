package cl.duoc.eventosgamer.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import cl.duoc.eventosgamer.api.dto.Dtos.CambioEstadoRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.CambioRolRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioDto;
import cl.duoc.eventosgamer.api.dto.Dtos.ComentarioModeracionDto;
import cl.duoc.eventosgamer.api.dto.Dtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoDetalle;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoNuevoRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.EventoResumen;
import cl.duoc.eventosgamer.api.dto.Dtos.ItemAgendaDto;
import cl.duoc.eventosgamer.api.dto.Dtos.LoginRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.LoginResponse;
import cl.duoc.eventosgamer.api.dto.Dtos.MarcaDto;
import cl.duoc.eventosgamer.api.dto.Dtos.MarcaRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.ModerarRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.PerfilDto;
import cl.duoc.eventosgamer.api.dto.Dtos.PublicidadDto;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroEmpresaRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.RegistroRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.UsuarioDto;
import cl.duoc.eventosgamer.api.dto.Dtos.ValoracionRequest;
import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Comentario;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.ItemAgenda;
import cl.duoc.eventosgamer.api.model.Marca;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.model.Servicio;
import cl.duoc.eventosgamer.api.model.Usuario;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("Dtos: objetos de entrada y salida de la API")
class DtosTest {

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

    private static Evento evento() {
        Evento e = new Evento(new Evento.DatosEvento("Copa Ñuñoa", "Resumen de la copa", "Descripción de la copa",
                Categoria.ESPORTS, "Valorant", Modalidad.PRESENCIAL, LocalDate.of(2027, 1, 10), LocalTime.of(15, 0),
                "Ñuñoa", "Av. Grecia 100", null), null);
        ReflectionTestUtils.setField(e, "id", 3L);
        return e;
    }

    @Test
    @DisplayName("EventoResumen.de copia solo los datos públicos del evento")
    void eventoResumenDe() {
        // Arrange
        Evento e = evento();

        // Act
        EventoResumen r = EventoResumen.de(e);

        // Assert
        assertThat(r.id()).isEqualTo(3L);
        assertThat(r.nombre()).isEqualTo("Copa Ñuñoa");
        assertThat(r.ciudad()).isEqualTo("Ñuñoa");
        assertThat(r.afiche()).isEqualTo("esports.svg");
        assertThat(r.popularidad()).isZero();
        assertThat(r.destacado()).isFalse();
    }

    @Test
    @DisplayName("EventoDetalle.de copia listas, servicios y agenda en estructuras inmutables")
    void eventoDetalleDe() {
        // Arrange
        Evento e = evento();
        e.getOrganizadores().add("GamerZone");
        e.getServicios().add(Servicio.COMIDA);
        ItemAgenda item = new ItemAgendaFalso();
        ReflectionTestUtils.setField(item, "horaInicio", LocalTime.of(15, 0));
        ReflectionTestUtils.setField(item, "horaFin", LocalTime.of(16, 0));
        ReflectionTestUtils.setField(item, "actividad", "Apertura");
        e.getAgenda().add(item);

        // Act
        EventoDetalle d = EventoDetalle.de(e, null);

        // Assert
        assertThat(d.organizadores()).containsExactly("GamerZone");
        assertThat(d.servicios()).containsExactly(Servicio.COMIDA);
        assertThat(d.agenda()).containsExactly(new ItemAgendaDto(LocalTime.of(15, 0), LocalTime.of(16, 0), "Apertura"));
        assertThat(d.direccion()).isEqualTo("Av. Grecia 100");
        assertThat(d.comunidad()).isNull();
    }

    // Subclase mínima para crear un ItemAgenda (su constructor es protegido porque solo JPA lo crea).
    private static final class ItemAgendaFalso extends ItemAgenda {
    }

    @Test
    @DisplayName("Los DTO de administración y perfil exponen sus datos")
    void dtosDeAdministracion() {
        // Arrange
        Instant ahora = Instant.now();

        // Act
        ComentarioModeracionDto c = new ComentarioModeracionDto(1L, 2L, "Evento", "Ana", "texto", "OCULTO", "Motivo", 3, ahora);
        PerfilDto p = new PerfilDto("Shadow_99", "dragon", List.of("Valorant"), true, false, true);

        // Assert
        assertThat(c.reportes()).isEqualTo(3);
        assertThat(c.motivo()).isEqualTo("Motivo");
        assertThat(c.creado()).isEqualTo(ahora);
        assertThat(new CambioRolRequest(Rol.ADMIN).rol()).isEqualTo(Rol.ADMIN);
        assertThat(new CambioEstadoRequest(false).activo()).isFalse();
        assertThat(new ModerarRequest(Comentario.Estado.OCULTO, "Spam").motivo()).isEqualTo("Spam");
        assertThat(p.gamertag()).isEqualTo("Shadow_99");
        assertThat(p.notificarRecordatorios()).isTrue();
    }

    @Test
    @DisplayName("Validaciones: estrellas entre 1 y 5, enlaces solo https y gamertag sin caracteres especiales")
    void validacionesBasicas() {
        // Arrange
        EventoNuevoRequest conJavascript = new EventoNuevoRequest("Nombre evento", "Resumen del evento",
                "Descripción suficientemente larga", Categoria.ESPORTS, "Valorant", Modalidad.ONLINE, LocalDate.now(),
                LocalTime.NOON, "Santiago", null, "javascript:alert(1)");

        // Act - Assert
        assertThat(validador.validate(new ValoracionRequest(0))).isNotEmpty();
        assertThat(validador.validate(new ValoracionRequest(6))).isNotEmpty();
        assertThat(validador.validate(new ValoracionRequest(5))).isEmpty();
        assertThat(validador.validate(conJavascript)).isNotEmpty();
        assertThat(validador.validate(new PerfilDto("<script>", "dragon", List.of(), false, false, false))).isNotEmpty();
        assertThat(validador.validate(new LoginRequest("no-es-correo", "x"))).isNotEmpty();
        assertThat(validador.validate(new ModerarRequest(null, null))).isNotEmpty();
    }

    // EFT: marcas de empresas y su publicidad.
    @Nested
    @DisplayName("Marcas y publicidad de empresas")
    class Marcas {

        private Marca marca() {
            Marca m = new Marca(new Usuario("marcas@hyperx.cl", "HyperX Chile", "$2a$10$hash", Rol.EMPRESA));
            ReflectionTestUtils.setField(m, "id", 4L);
            m.setNombre("HyperX");
            m.setMensaje("Audífonos gamer con sonido envolvente");
            m.setOferta("20% dcto");
            m.setTema(2);
            m.setSitioWeb("https://hyperx.cl");
            m.getSecciones().add(SeccionPublicidad.INICIO);
            m.getEventos().add(9L);
            m.getEventos().add(2L);
            return m;
        }

        private MarcaRequest solicitud(String nombre, Integer tema, String sitioWeb, Set<Long> eventos) {
            return new MarcaRequest(nombre, "Audífonos gamer con sonido envolvente", null, tema, sitioWeb,
                    Set.of(SeccionPublicidad.INICIO), eventos, true);
        }

        @Test
        @DisplayName("MarcaDto.de copia la marca con los eventos ordenados y secciones inmutables")
        void marcaDtoDe() {
            // Arrange
            Marca m = marca();

            // Act
            MarcaDto d = MarcaDto.de(m);

            // Assert
            assertThat(d.id()).isEqualTo(4L);
            assertThat(d.nombre()).isEqualTo("HyperX");
            assertThat(d.oferta()).isEqualTo("20% dcto");
            assertThat(d.tema()).isEqualTo(2);
            assertThat(d.sitioWeb()).isEqualTo("https://hyperx.cl");
            assertThat(d.secciones()).containsExactly(SeccionPublicidad.INICIO);
            assertThat(d.eventos()).containsExactly(2L, 9L);
            assertThat(d.activa()).isTrue();
            m.getSecciones().add(SeccionPublicidad.BUSQUEDA);
            assertThat(d.secciones()).as("el DTO no cambia si después cambia la entidad").hasSize(1);
        }

        @Test
        @DisplayName("PublicidadDto.de expone solo la publicidad, nunca el correo ni datos de la cuenta de la empresa")
        void publicidadDtoDe() {
            // Arrange
            Marca m = marca();

            // Act
            PublicidadDto p = PublicidadDto.de(m);

            // Assert
            assertThat(p).isEqualTo(new PublicidadDto("HyperX", "Audífonos gamer con sonido envolvente", "20% dcto", 2,
                    "https://hyperx.cl"));
            assertThat(p.toString()).doesNotContain("marcas@hyperx.cl", "HyperX Chile", "$2a$10$hash");
        }

        @Test
        @DisplayName("Una marca válida pasa la validación; tema fuera de 1 a 3, enlaces no https o eventos inválidos no")
        void validacionMarca() {
            // Arrange
            MarcaRequest valida = solicitud("Logitech G", 1, "https://logitechg.com/es-cl", Set.of(1L, 2L));

            // Act - Assert
            assertThat(validador.validate(valida)).isEmpty();
            assertThat(validador.validate(solicitud("Logitech G", 0, null, Set.of()))).isNotEmpty();
            assertThat(validador.validate(solicitud("Logitech G", 4, null, Set.of()))).isNotEmpty();
            assertThat(validador.validate(solicitud("Logitech G", null, null, Set.of()))).isNotEmpty();
            assertThat(validador.validate(solicitud("Logitech G", 1, "http://inseguro.cl", Set.of()))).isNotEmpty();
            assertThat(validador.validate(solicitud("Logitech G", 1, "javascript:alert(1)", Set.of()))).isNotEmpty();
            assertThat(validador.validate(solicitud("Logitech G", 1, "https://x.cl/\"onmouseover=", Set.of()))).isNotEmpty();
            assertThat(validador.validate(solicitud("Logitech G", 1, null, Set.of(-1L)))).isNotEmpty();
            assertThat(validador.validate(solicitud("<b>Marca</b>", 1, null, Set.of()))).isNotEmpty();
            assertThat(validador.validate(solicitud("Logitech G", 1, null, null))).isNotEmpty();
        }

        @Test
        @DisplayName("El registro de empresa acepta razones sociales reales y exige una contraseña con letras y números")
        void validacionRegistroEmpresa() {
            // Arrange
            RegistroEmpresaRequest valida = new RegistroEmpresaRequest("Comercial Ñuñoa & Cía. Ltda.", "contacto@nunoa.cl", "Empresa2026");

            // Act - Assert
            assertThat(validador.validate(valida)).isEmpty();
            assertThat(validador.validate(new RegistroEmpresaRequest("<script>", "contacto@nunoa.cl", "Empresa2026"))).isNotEmpty();
            assertThat(validador.validate(new RegistroEmpresaRequest("Empresa", "no-es-correo", "Empresa2026"))).isNotEmpty();
            assertThat(validador.validate(new RegistroEmpresaRequest("Empresa", "contacto@nunoa.cl", "solotexto"))).isNotEmpty();
        }
    }

    // Ética / no discriminación: los nombres reales de Chile y del mundo (tildes, ñ, apellidos compuestos,
    // apóstrofos, nombres mapuche o vietnamitas) deben aceptarse; solo se rechazan caracteres que no forman nombres.
    @Nested
    @DisplayName("Sesgo: nombres diversos en el registro y en la creación de usuarios")
    class NombresDiversos {

        @ParameterizedTest(name = "Se acepta el nombre \"{0}\"")
        @ValueSource(strings = {"María José O'Ryan", "Ñancupil", "José Pérez-Cotapos", "Nguyễn Văn An",
                "Begoña Ñúñez", "Zoë Müller", "Anaís Huenchumilla", "J.R. Smith", "Li Na", "Øyvind Ærø",
                "François D'Alembert", "Aymara Quispe Mamani",
                // Regresión: el apóstrofo tipográfico que ponen los teclados de iPhone y Mac.
                "Bernardo O’Higgins", "María José O’Ryan"})
        @DisplayName("Registro acepta nombres reales con tildes, ñ, guiones y apóstrofos")
        void registroAceptaNombres(String nombre) {
            // Arrange
            RegistroRequest req = new RegistroRequest(nombre, "persona@correo.cl", "Clave2026");
            CrearUsuarioRequest crear = new CrearUsuarioRequest(nombre, "persona@correo.cl", "Clave2026", Rol.USER);

            // Act - Assert
            assertThat(validador.validate(req)).isEmpty();
            assertThat(validador.validate(crear)).isEmpty();
        }

        @ParameterizedTest(name = "Se rechaza el nombre \"{0}\"")
        @ValueSource(strings = {"<script>alert(1)</script>", "Robert'); DROP TABLE usuario;--", "Juan123", "a",
                "Nombre@correo", "Emoji 😀"})
        @DisplayName("Solo se rechazan caracteres que no forman parte de un nombre")
        void rechazaCaracteresInvalidos(String nombre) {
            // Arrange
            RegistroRequest req = new RegistroRequest(nombre, "persona@correo.cl", "Clave2026");

            // Act - Assert
            assertThat(validador.validate(req)).isNotEmpty();
        }

        @Test
        @DisplayName("La contraseña exige letras y números, sin importar el idioma del resto del texto")
        void politicaDeContrasena() {
            // Arrange
            RegistroRequest debil = new RegistroRequest("Ana", "ana@correo.cl", "solotexto");
            RegistroRequest valida = new RegistroRequest("Ana", "ana@correo.cl", "ñandú2026");

            // Act - Assert
            assertThat(validador.validate(debil)).isNotEmpty();
            assertThat(validador.validate(valida)).isEmpty();
        }
    }

    // Privacidad: ninguna respuesta de la API debe incluir el hash de la contraseña.
    @Nested
    @DisplayName("Privacidad: los DTO de salida no exponen contraseñas ni hashes")
    class Privacidad {

        private static List<String> componentes(Class<?> tipo) {
            return Arrays.stream(tipo.getRecordComponents()).map(RecordComponent::getName)
                    .map(String::toLowerCase).toList();
        }

        @Test
        @DisplayName("UsuarioDto, ComentarioDto, LoginResponse y ComentarioModeracionDto no tienen campos de contraseña")
        void sinCamposDeContrasena() {
            // Arrange
            List<Class<?>> salidas = List.of(UsuarioDto.class, ComentarioDto.class, LoginResponse.class,
                    ComentarioModeracionDto.class, EventoDetalle.class, PerfilDto.class, MarcaDto.class,
                    PublicidadDto.class);

            // Act
            List<String> campos = salidas.stream().flatMap(t -> componentes(t).stream()).toList();

            // Assert
            assertThat(campos).noneMatch(c -> c.contains("password") || c.contains("hash") || c.contains("clave"));
        }

        @Test
        @DisplayName("El texto de un UsuarioDto no contiene la contraseña")
        void toStringSinContrasena() {
            // Arrange
            UsuarioDto dto = new UsuarioDto(1L, "Ana", "ana@correo.cl", "USER", true);
            ComentarioDto c = new ComentarioDto(1L, "Ana", "Hola", Instant.EPOCH, true);

            // Act
            String texto = Stream.of(dto.toString(), c.toString()).reduce("", String::concat);

            // Assert
            assertThat(texto).doesNotContainIgnoringCase("password").contains("ana@correo.cl");
            assertThat(List.of(dto.activo(), c.propio())).containsOnly(true);
        }
    }
}
