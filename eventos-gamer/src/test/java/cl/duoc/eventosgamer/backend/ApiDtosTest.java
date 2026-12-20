package cl.duoc.eventosgamer.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import cl.duoc.eventosgamer.backend.ApiDtos.CambioEstadoRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.CambioRolRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.Comentario;
import cl.duoc.eventosgamer.backend.ApiDtos.ComentarioModeracion;
import cl.duoc.eventosgamer.backend.ApiDtos.ComentarioRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.Compartido;
import cl.duoc.eventosgamer.backend.ApiDtos.CompartirRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.Comunidad;
import cl.duoc.eventosgamer.backend.ApiDtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoDetalle;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoNuevo;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoResumen;
import cl.duoc.eventosgamer.backend.ApiDtos.Filtros;
import cl.duoc.eventosgamer.backend.ApiDtos.Foto;
import cl.duoc.eventosgamer.backend.ApiDtos.Inicio;
import cl.duoc.eventosgamer.backend.ApiDtos.ItemAgenda;
import cl.duoc.eventosgamer.backend.ApiDtos.LoginRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.ApiDtos.Marca;
import cl.duoc.eventosgamer.backend.ApiDtos.MarcaRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.ModerarRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.PerfilDto;
import cl.duoc.eventosgamer.backend.ApiDtos.Publicidad;
import cl.duoc.eventosgamer.backend.ApiDtos.RegistroEmpresaRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.RegistroRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.UsuarioDto;
import cl.duoc.eventosgamer.backend.ApiDtos.ValoracionRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.Video;
import cl.duoc.eventosgamer.backend.ApiDtos.VideoRequest;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.Modalidad;
import cl.duoc.eventosgamer.model.Servicio;

@DisplayName("ApiDtos: contratos JSON con la API")
class ApiDtosTest {

    @Test
    @DisplayName("Comentario convierte la fecha UTC a la hora de Santiago")
    void comentarioConvierteAHoraDeSantiago() {
        // Arrange
        Comentario c = new Comentario(7L, "Diego", "¡Nos vemos!", Instant.parse("2026-12-14T20:00:00Z"), false);

        // Act
        LocalDateTime local = c.creadoLocal();

        // Assert (diciembre: horario de verano de Chile, UTC-3)
        assertThat(local).isEqualTo(LocalDateTime.of(2026, 12, 14, 17, 0));
        assertThat(c.propio()).isFalse();
    }

    @Test
    @DisplayName("Comentario sin fecha devuelve null en vez de fallar")
    void comentarioSinFecha() {
        // Arrange
        Comentario c = new Comentario(8L, "Ana", "Hola", null, true);

        // Act
        LocalDateTime local = c.creadoLocal();

        // Assert
        assertThat(local).isNull();
        assertThat(c.propio()).isTrue();
    }

    @Test
    @DisplayName("Los DTO de autenticación y usuarios guardan sus datos")
    void dtosDeAutenticacionYUsuarios() {
        // Arrange
        LoginRequest login = new LoginRequest("ana@correo.cl", "Clave2026");
        LoginResponse respuesta = new LoginResponse("jwt", "Bearer", 1800, "ana@correo.cl", "Ana", List.of("USER"));
        RegistroRequest registro = new RegistroRequest("Ana", "ana@correo.cl", "Clave2026");
        UsuarioDto usuario = new UsuarioDto(1L, "Ana", "ana@correo.cl", "USER", true);
        CrearUsuarioRequest crear = new CrearUsuarioRequest("María José O'Ryan", "mj@correo.cl", "Clave2026", "ADMIN");

        // Act
        CambioRolRequest rol = new CambioRolRequest(crear.rol());
        CambioEstadoRequest estado = new CambioEstadoRequest(!usuario.activo());

        // Assert
        assertThat(login.email()).isEqualTo(respuesta.email()).isEqualTo(registro.email());
        assertThat(respuesta.expiraEnSegundos()).isEqualTo(1800);
        assertThat(crear.nombre()).isEqualTo("María José O'Ryan");
        assertThat(rol.rol()).isEqualTo("ADMIN");
        assertThat(estado.activo()).isFalse();
    }

    @Test
    @DisplayName("Los DTO de moderación conservan estado, motivo y reportes")
    void dtosDeModeracion() {
        // Arrange
        Instant creado = Instant.parse("2026-12-01T12:00:00Z");

        // Act
        ModerarRequest moderar = new ModerarRequest("OCULTO", "Lenguaje ofensivo");
        ComentarioModeracion c = new ComentarioModeracion(3L, 1L, "Liga Andina", "Diego", "texto", "OCULTO",
                moderar.motivo(), 3, creado);

        // Assert
        assertThat(c.estado()).isEqualTo(moderar.estado());
        assertThat(c.motivo()).isEqualTo("Lenguaje ofensivo");
        assertThat(c.reportes()).isEqualTo(3);
        assertThat(c.creado()).isEqualTo(creado);
    }

    @Test
    @DisplayName("Los DTO de eventos y comunidad se arman y se comparan por valor")
    void dtosDeEventosYComunidad() {
        // Arrange
        LocalDate fecha = LocalDate.of(2026, 12, 20);
        LocalTime hora = LocalTime.of(18, 0);
        Comunidad comunidad = new Comunidad("Ana", true, List.of(new Foto(1L, "Escenario")),
                List.of(new Video("dQw4w9WgXcQ", "Tráiler")), 4.5, 2, 5, List.of(), 1);
        EventoResumen resumen = new EventoResumen(1L, "Liga Andina", "Final", Categoria.ESPORTS, "Valorant",
                Modalidad.PRESENCIAL, fecha, hora, "Ñuñoa", "esports.svg", 10, true);

        // Act
        EventoDetalle detalle = new EventoDetalle(1L, "Liga Andina", "Final", "Descripción", Categoria.ESPORTS,
                "Valorant", Modalidad.PRESENCIAL, fecha, hora, "Ñuñoa", "Av. Grecia 2001", null, "esports.svg", true,
                List.of("GamerZone"), List.of(), List.of(), Set.of(Servicio.COMIDA),
                List.of(new ItemAgenda(hora, hora.plusHours(2), "Final")), comunidad);
        EventoNuevo nuevo = new EventoNuevo("Liga Andina", "Final", "Descripción", Categoria.ESPORTS, "Valorant",
                Modalidad.PRESENCIAL, fecha, hora, "Ñuñoa", "Av. Grecia 2001", null);
        Inicio inicio = new Inicio(List.of(resumen), List.of(), List.of(resumen));
        Filtros filtros = new Filtros(List.of(Categoria.values()), List.of("Valorant"), List.of("Ñuñoa"),
                List.of(Modalidad.values()));

        // Assert
        assertThat(detalle.comunidad().fotos()).extracting(Foto::descripcion).containsExactly("Escenario");
        assertThat(detalle.agenda().get(0).horaFin()).isEqualTo(LocalTime.of(20, 0));
        assertThat(nuevo.ciudad()).isEqualTo(resumen.ciudad());
        assertThat(inicio.destacados()).containsExactly(resumen);
        assertThat(filtros.ciudades()).containsExactly("Ñuñoa");
        assertThat(new Video("dQw4w9WgXcQ", "Tráiler")).isEqualTo(comunidad.videos().get(0));
    }

    @Test
    @DisplayName("Los DTO de interacción (comentar, valorar, compartir, perfil) guardan sus datos")
    void dtosDeInteraccion() {
        // Arrange
        Instant ahora = Instant.parse("2026-12-01T12:00:00Z");

        // Act
        ComentarioRequest comentario = new ComentarioRequest("¡Buen evento!");
        ValoracionRequest valoracion = new ValoracionRequest(5);
        VideoRequest video = new VideoRequest("https://youtu.be/dQw4w9WgXcQ", "Final");
        CompartirRequest compartir = new CompartirRequest(Destino.WHATSAPP, "Vamos");
        Compartido compartido = new Compartido(1L, "Liga Andina", "Ana", "Vamos", ahora);
        PerfilDto perfil = new PerfilDto("NeoGamer", "dragon", List.of("Valorant"), true, false, true);

        // Assert
        assertThat(comentario.texto()).isEqualTo("¡Buen evento!");
        assertThat(valoracion.estrellas()).isEqualTo(5);
        assertThat(video.url()).startsWith("https://");
        assertThat(compartir.destino()).isEqualTo(Destino.WHATSAPP);
        assertThat(compartido.mensaje()).isEqualTo(compartir.mensaje());
        assertThat(perfil.notificarRecordatorios()).isTrue();
    }

    @Test
    @DisplayName("Los DTO del portal de empresas guardan sus datos y se comparan por valor")
    void dtosDelPortalDeEmpresas() {
        // Arrange
        RegistroEmpresaRequest registro = new RegistroEmpresaRequest("Byte & Co.", "contacto@byte.cl", "Marca2026");
        MarcaRequest solicitud = new MarcaRequest("NovaGear", "Periféricos para competir", null, 2, null,
                Set.of("INICIO"), Set.of(7L), true);

        // Act
        Marca marca = new Marca(5L, solicitud.nombre(), solicitud.mensaje(), solicitud.oferta(), solicitud.tema(),
                solicitud.sitioWeb(), solicitud.secciones(), List.copyOf(solicitud.eventos()), solicitud.activa());
        Publicidad aviso = new Publicidad(marca.nombre(), marca.mensaje(), marca.oferta(), marca.tema(), marca.sitioWeb());

        // Assert
        assertThat(registro.nombre()).isEqualTo("Byte & Co.");
        assertThat(registro.email()).isEqualTo("contacto@byte.cl");
        assertThat(registro.password()).isEqualTo("Marca2026");
        assertThat(marca.secciones()).containsExactly("INICIO");
        assertThat(marca.eventos()).containsExactly(7L);
        assertThat(marca.activa()).isTrue();
        assertThat(aviso).isEqualTo(new Publicidad("NovaGear", "Periféricos para competir", null, 2, null));
    }
}
