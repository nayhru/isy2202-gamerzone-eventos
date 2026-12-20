package cl.duoc.eventosgamer.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import cl.duoc.eventosgamer.api.dto.Dtos.MarcaDto;
import cl.duoc.eventosgamer.api.dto.Dtos.MarcaRequest;
import cl.duoc.eventosgamer.api.dto.Dtos.PublicidadDto;
import cl.duoc.eventosgamer.api.model.Categoria;
import cl.duoc.eventosgamer.api.model.Evento;
import cl.duoc.eventosgamer.api.model.Marca;
import cl.duoc.eventosgamer.api.model.Modalidad;
import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.SeccionPublicidad;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.EventoRepository;
import cl.duoc.eventosgamer.api.repository.MarcaRepository;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("MarcaService: portal de empresas y publicidad")
class MarcaServiceTest {

    private static final String CORREO = "marcas@hyperx.cl";

    @Mock
    private MarcaRepository marcas;

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private EventoRepository eventos;

    @InjectMocks
    private MarcaService servicio;

    private ListAppender<ILoggingEvent> logs;
    private Logger logger;

    @BeforeEach
    void capturarLogs() {
        logger = (Logger) LoggerFactory.getLogger(MarcaService.class);
        logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void soltarLogs() {
        logger.detachAppender(logs);
    }

    private static Usuario cuenta(Rol rol, boolean activa) {
        Usuario u = new Usuario(CORREO, "HyperX Chile", "hash", rol);
        u.setActivo(activa);
        return u;
    }

    private static Evento evento(long id) {
        Evento e = new Evento(new Evento.DatosEvento("Copa " + id, "Resumen", "Descripción", Categoria.ESPORTS,
                "Valorant", Modalidad.ONLINE, LocalDate.now().plusDays(5), LocalTime.NOON, "Santiago", null, null), null);
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    private static Marca marca(long id, String nombre) {
        Marca m = new Marca(cuenta(Rol.EMPRESA, true));
        ReflectionTestUtils.setField(m, "id", id);
        m.setNombre(nombre);
        m.setMensaje("Mensaje de " + nombre);
        return m;
    }

    private static MarcaRequest solicitud(String oferta, String sitioWeb, Set<Long> eventos) {
        return new MarcaRequest("  HyperX  ", "  Audífonos gamer con sonido envolvente  ", oferta, 2, sitioWeb,
                Set.of(SeccionPublicidad.INICIO, SeccionPublicidad.DETALLE_EVENTO), eventos, true);
    }

    private static HttpStatus estado(Throwable e) {
        return HttpStatus.valueOf(((ResponseStatusException) e).getStatusCode().value());
    }

    // Devuelve como existentes solo los eventos cuyo id está en la lista dada.
    private void eventosExistentes(Long... ids) {
        List<Long> existentes = List.of(ids);
        when(eventos.findAllById(any())).thenAnswer(inv -> {
            List<Evento> encontrados = new ArrayList<>();
            for (Object id : (Collection<?>) inv.getArgument(0)) {
                if (existentes.contains(id)) {
                    encontrados.add(evento((Long) id));
                }
            }
            return encontrados;
        });
    }

    @Test
    @DisplayName("mias entrega las marcas de la empresa autenticada como DTO")
    void mias() {
        // Arrange
        when(marcas.findByEmpresaEmailOrderByNombreAsc(CORREO)).thenReturn(List.of(marca(1L, "HyperX")));

        // Act
        List<MarcaDto> lista = servicio.mias(CORREO);

        // Assert
        assertThat(lista).singleElement().satisfies(d -> {
            assertThat(d.id()).isEqualTo(1L);
            assertThat(d.nombre()).isEqualTo("HyperX");
        });
    }

    @Nested
    @DisplayName("Crear marcas")
    class Crear {

        @Test
        @DisplayName("Una empresa activa crea la marca con textos recortados, secciones y eventos existentes")
        void creaMarca() {
            // Arrange
            when(usuarios.findByEmail(CORREO)).thenReturn(Optional.of(cuenta(Rol.EMPRESA, true)));
            when(marcas.findByEmpresaEmailOrderByNombreAsc(CORREO)).thenReturn(List.of());
            eventosExistentes(3L, 5L);
            when(marcas.save(any(Marca.class))).thenAnswer(inv -> {
                Marca m = inv.getArgument(0);
                ReflectionTestUtils.setField(m, "id", 40L);
                return m;
            });

            // Act
            MarcaDto dto = servicio.crear(CORREO, solicitud("  20% dcto  ", " https://hyperx.cl ", Set.of(5L, 3L)));

            // Assert
            assertThat(dto.id()).isEqualTo(40L);
            assertThat(dto.nombre()).isEqualTo("HyperX");
            assertThat(dto.mensaje()).isEqualTo("Audífonos gamer con sonido envolvente");
            assertThat(dto.oferta()).isEqualTo("20% dcto");
            assertThat(dto.sitioWeb()).isEqualTo("https://hyperx.cl");
            assertThat(dto.tema()).isEqualTo(2);
            assertThat(dto.activa()).isTrue();
            assertThat(dto.secciones()).containsExactlyInAnyOrder(SeccionPublicidad.INICIO, SeccionPublicidad.DETALLE_EVENTO);
            assertThat(dto.eventos()).containsExactly(3L, 5L);
            assertThat(logs.list).anySatisfy(ev -> assertThat(ev.getFormattedMessage())
                    .isEqualTo("Empresa marcas@hyperx.cl registró la marca 40"));
        }

        @Test
        @DisplayName("Una oferta o sitio web en blanco o ausente se guarda como vacío (null)")
        void blancosANulo() {
            // Arrange
            when(usuarios.findByEmail(CORREO)).thenReturn(Optional.of(cuenta(Rol.EMPRESA, true)));
            when(marcas.findByEmpresaEmailOrderByNombreAsc(CORREO)).thenReturn(List.of());
            eventosExistentes();
            when(marcas.save(any(Marca.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            MarcaDto blancos = servicio.crear(CORREO, solicitud("   ", "", Set.of()));
            MarcaDto nulos = servicio.crear(CORREO, solicitud(null, null, Set.of()));

            // Assert
            assertThat(blancos.oferta()).isNull();
            assertThat(blancos.sitioWeb()).isNull();
            assertThat(nulos.oferta()).isNull();
            assertThat(nulos.sitioWeb()).isNull();
            assertThat(nulos.eventos()).isEmpty();
        }

        @Test
        @DisplayName("Una cuenta inexistente, de usuario común, administradora o desactivada recibe 403")
        void soloEmpresasActivas() {
            // Arrange
            when(usuarios.findByEmail(anyString())).thenReturn(Optional.empty());
            when(usuarios.findByEmail("user@correo.cl")).thenReturn(Optional.of(cuenta(Rol.USER, true)));
            when(usuarios.findByEmail("admin@correo.cl")).thenReturn(Optional.of(cuenta(Rol.ADMIN, true)));
            when(usuarios.findByEmail("inactiva@correo.cl")).thenReturn(Optional.of(cuenta(Rol.EMPRESA, false)));
            MarcaRequest req = solicitud(null, null, Set.of());

            // Act - Assert
            for (String correo : List.of("nadie@correo.cl", "user@correo.cl", "admin@correo.cl", "inactiva@correo.cl")) {
                assertThatThrownBy(() -> servicio.crear(correo, req))
                        .as(correo)
                        .isInstanceOf(ResponseStatusException.class)
                        .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.FORBIDDEN));
            }
            verify(marcas, never()).save(any());
        }

        @Test
        @DisplayName("Con el máximo de marcas alcanzado responde 409 y no guarda")
        void maximoDeMarcas() {
            // Arrange
            List<Marca> diez = new ArrayList<>();
            for (long i = 1; i <= MarcaService.MAX_MARCAS; i++) {
                diez.add(marca(i, "Marca " + i));
            }
            when(usuarios.findByEmail(CORREO)).thenReturn(Optional.of(cuenta(Rol.EMPRESA, true)));
            when(marcas.findByEmpresaEmailOrderByNombreAsc(CORREO)).thenReturn(diez);

            // Act - Assert
            assertThatThrownBy(() -> servicio.crear(CORREO, solicitud(null, null, Set.of())))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.CONFLICT))
                    .hasMessageContaining("máximo de 10 marcas");
            verify(marcas, never()).save(any());
        }

        @Test
        @DisplayName("Con nueve marcas todavía se puede crear la décima")
        void novenaMarcaPermiteOtra() {
            // Arrange
            List<Marca> nueve = new ArrayList<>();
            for (long i = 1; i < MarcaService.MAX_MARCAS; i++) {
                nueve.add(marca(i, "Marca " + i));
            }
            when(usuarios.findByEmail(CORREO)).thenReturn(Optional.of(cuenta(Rol.EMPRESA, true)));
            when(marcas.findByEmpresaEmailOrderByNombreAsc(CORREO)).thenReturn(nueve);
            eventosExistentes();
            when(marcas.save(any(Marca.class))).thenAnswer(inv -> inv.getArgument(0));

            // Act
            MarcaDto dto = servicio.crear(CORREO, solicitud(null, null, Set.of()));

            // Assert
            assertThat(dto.nombre()).isEqualTo("HyperX");
        }

        @Test
        @DisplayName("Si algún evento seleccionado no existe responde 400 y no guarda")
        void eventoInexistente() {
            // Arrange
            when(usuarios.findByEmail(CORREO)).thenReturn(Optional.of(cuenta(Rol.EMPRESA, true)));
            when(marcas.findByEmpresaEmailOrderByNombreAsc(CORREO)).thenReturn(List.of());
            eventosExistentes(3L);

            // Act - Assert
            assertThatThrownBy(() -> servicio.crear(CORREO, solicitud(null, null, Set.of(3L, 999L))))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.BAD_REQUEST));
            verify(marcas, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Actualizar marcas (control de acceso por objeto)")
    class Actualizar {

        @Test
        @DisplayName("La empresa dueña actualiza su marca y las secciones y eventos se reemplazan")
        void actualizaPropia() {
            // Arrange
            Marca existente = marca(8L, "Nombre antiguo");
            existente.getSecciones().add(SeccionPublicidad.BUSQUEDA);
            existente.getEventos().add(1L);
            when(marcas.findByIdAndEmpresaEmail(8L, CORREO)).thenReturn(Optional.of(existente));
            eventosExistentes(5L);
            MarcaRequest req = new MarcaRequest("HyperX", "Nuevo mensaje de la marca", null, 3, null,
                    Set.of(SeccionPublicidad.INICIO), Set.of(5L), false);

            // Act
            MarcaDto dto = servicio.actualizar(CORREO, 8L, req);

            // Assert
            assertThat(dto.id()).isEqualTo(8L);
            assertThat(dto.nombre()).isEqualTo("HyperX");
            assertThat(dto.tema()).isEqualTo(3);
            assertThat(dto.activa()).isFalse();
            assertThat(existente.getSecciones()).containsExactly(SeccionPublicidad.INICIO);
            assertThat(existente.getEventos()).containsExactly(5L);
            assertThat(logs.list).anySatisfy(ev -> assertThat(ev.getFormattedMessage())
                    .isEqualTo("Empresa marcas@hyperx.cl actualizó la marca 8"));
        }

        @Test
        @DisplayName("Una marca ajena o inexistente responde 404, sin revelar cuál de los dos casos es, y queda en el log")
        void marcaAjena404() {
            // Arrange
            when(marcas.findByIdAndEmpresaEmail(anyLong(), anyString())).thenReturn(Optional.empty());

            // Act - Assert
            assertThatThrownBy(() -> servicio.actualizar("otra@empresa.cl", 8L, solicitud(null, null, Set.of())))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.NOT_FOUND))
                    .hasMessageContaining("Marca no encontrada");
            verify(eventos, never()).findAllById(any());
            assertThat(logs.list).anySatisfy(ev -> {
                assertThat(ev.getLevel()).isEqualTo(Level.WARN);
                assertThat(ev.getFormattedMessage()).contains("otra@empresa.cl", "8");
            });
        }

        @Test
        @DisplayName("Si un evento no existe al actualizar responde 400 y la marca no cambia")
        void eventoInexistenteNoModifica() {
            // Arrange
            Marca existente = marca(8L, "Nombre antiguo");
            when(marcas.findByIdAndEmpresaEmail(8L, CORREO)).thenReturn(Optional.of(existente));
            eventosExistentes();

            // Act - Assert
            assertThatThrownBy(() -> servicio.actualizar(CORREO, 8L, solicitud(null, null, Set.of(77L))))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.BAD_REQUEST));
            assertThat(existente.getNombre()).isEqualTo("Nombre antiguo");
        }
    }

    @Test
    @DisplayName("publicidad y presentesEnEvento entregan solo los datos públicos de las marcas")
    void publicidad() {
        // Arrange
        Marca m = marca(1L, "HyperX");
        m.setOferta("2x1");
        when(marcas.activasEnSeccion(SeccionPublicidad.INICIO)).thenReturn(List.of(m));
        when(marcas.presentesEnEvento(4L)).thenReturn(List.of(m));

        // Act
        List<PublicidadDto> porSeccion = servicio.publicidad(SeccionPublicidad.INICIO);
        List<PublicidadDto> enEvento = servicio.presentesEnEvento(4L);

        // Assert
        assertThat(porSeccion).containsExactly(new PublicidadDto("HyperX", "Mensaje de HyperX", "2x1", 1, null));
        assertThat(enEvento).isEqualTo(porSeccion);
        assertThat(porSeccion.get(0).toString()).doesNotContain(CORREO);
    }
}
