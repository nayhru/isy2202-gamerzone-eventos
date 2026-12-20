package cl.duoc.eventosgamer.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;

import cl.duoc.eventosgamer.backend.ApiDtos.Compartido;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoDetalle;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoNuevo;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoResumen;
import cl.duoc.eventosgamer.backend.ApiDtos.Filtros;
import cl.duoc.eventosgamer.backend.ApiDtos.Foto;
import cl.duoc.eventosgamer.backend.ApiDtos.Inicio;
import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.ApiDtos.Marca;
import cl.duoc.eventosgamer.backend.ApiDtos.MarcaRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.PerfilDto;
import cl.duoc.eventosgamer.backend.ApiDtos.Publicidad;
import cl.duoc.eventosgamer.backend.ApiDtos.UsuarioDto;
import cl.duoc.eventosgamer.backend.ApiDtos.Video;
import cl.duoc.eventosgamer.backend.ApiDtos.VideoRequest;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.Modalidad;

// Prueba el cliente HTTPS real contra una API simulada local (HttpsServer del JDK) que usa un certificado
// exclusivo de las pruebas (no el del sitio). Así se verifica TLS con truststore propio, el token JWT, el CSRF "double submit"
// y la traducción de errores HTTP a mensajes genéricos, sin levantar el backend ni el contexto de Spring.
class BackendClientTest {

    // Certificado exclusivo de las pruebas (src/test/resources/tls), distinto del certificado real del sitio.
    // Su contraseña no protege nada fuera de las pruebas; la del certificado real vive solo en el archivo .env.
    private static final String KEYSTORE = "src/test/resources/tls/prueba-keystore.p12";
    private static final String TRUSTSTORE = "src/test/resources/tls/prueba-truststore.p12";
    private static final String CLAVE_SOLO_PRUEBAS = "solo-para-pruebas";
    private static final String TOKEN = "jwt-de-prueba";
    private static final String JSON = "application/json";

    private static final String EVENTO_RESUMEN = """
            {"id":1,"nombre":"Torneo LoL","resumen":"Final regional","categoria":"ESPORTS","juego":"League of Legends",
             "modalidad":"PRESENCIAL","fecha":"2026-12-05","hora":"18:00:00","ciudad":"Santiago","afiche":null,
             "popularidad":10,"destacado":true}""";

    private static final String EVENTO_DETALLE = """
            {"id":7,"nombre":"LAN Retro","resumen":"Clásicos","descripcion":"Juegos de los 90","categoria":"RETRO",
             "juego":"Doom","modalidad":"ONLINE","fecha":"2026-12-10","hora":"20:00:00","ciudad":"Valparaíso",
             "direccion":null,"enlaceTransmision":"https://www.twitch.tv/gamerzone","afiche":null,"destacado":false,
             "organizadores":["GamerZone"],"expositores":[],"requisitos":[],"servicios":[],"agenda":[],
             "comunidad":{"publicadoPor":"ana@gamerzone.cl","puedeAgregarMedios":true,"fotos":[],"videos":[],
             "promedioEstrellas":4.5,"totalValoraciones":2,"miValoracion":5,"comentarios":[],"vecesCompartido":3}}""";

    private static final String PERFIL = """
            {"gamertag":"NeoGamer","avatar":"avatar1","juegos":["Doom"],"notificarCorreo":true,
             "notificarNuevosEventos":false,"notificarRecordatorios":true}""";

    private static HttpsServer servidor;
    private static ExecutorService hilos;
    private static String baseUrl;

    private static final List<Solicitud> solicitudes = new CopyOnWriteArrayList<>();
    private static volatile Respuesta respuesta;

    private BackendClient cliente;

    // Lo que la API simulada recibió en cada llamada.
    private record Solicitud(String metodo, String ruta, String query, Headers headers, byte[] cuerpo) {

        String header(String nombre) {
            return headers.getFirst(nombre);
        }

        String cuerpoTexto() {
            return new String(cuerpo, StandardCharsets.UTF_8);
        }
    }

    // Lo que la API simulada responde a la próxima llamada.
    private record Respuesta(int status, String contentType, byte[] cuerpo) {

        static Respuesta json(int status, String cuerpo) {
            return new Respuesta(status, JSON, cuerpo.getBytes(StandardCharsets.UTF_8));
        }
    }

    @BeforeAll
    static void iniciarApiSimulada() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = new FileSystemResource(KEYSTORE).getInputStream()) {
            ks.load(in, CLAVE_SOLO_PRUEBAS.toCharArray());
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, CLAVE_SOLO_PRUEBAS.toCharArray());
        SSLContext tls = SSLContext.getInstance("TLS");
        tls.init(kmf.getKeyManagers(), null, null);

        servidor = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.setHttpsConfigurator(new HttpsConfigurator(tls));
        servidor.createContext("/", BackendClientTest::atender);
        hilos = Executors.newFixedThreadPool(2);
        servidor.setExecutor(hilos);
        servidor.start();
        // El certificado de pruebas incluye 127.0.0.1 en su SAN, así que la validación del nombre se cumple.
        baseUrl = "https://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterAll
    static void detenerApiSimulada() {
        servidor.stop(0);
        hilos.shutdownNow();
    }

    @BeforeEach
    void preparar() throws Exception {
        solicitudes.clear();
        respuesta = Respuesta.json(200, "{}");
        cliente = nuevoCliente(baseUrl);
    }

    private static BackendClient nuevoCliente(String url) throws Exception {
        return new BackendClient(url, new FileSystemResource(TRUSTSTORE), CLAVE_SOLO_PRUEBAS);
    }

    private static void atender(HttpExchange intercambio) throws IOException {
        try (intercambio) {
            byte[] cuerpo = intercambio.getRequestBody().readAllBytes();
            solicitudes.add(new Solicitud(intercambio.getRequestMethod(), intercambio.getRequestURI().getPath(),
                    intercambio.getRequestURI().getQuery(), intercambio.getRequestHeaders(), cuerpo));
            Respuesta r = respuesta;
            if (r.contentType() != null) {
                intercambio.getResponseHeaders().set("Content-Type", r.contentType());
            }
            if (r.cuerpo().length == 0) {
                intercambio.sendResponseHeaders(r.status(), -1);
            } else {
                intercambio.sendResponseHeaders(r.status(), r.cuerpo().length);
                try (OutputStream out = intercambio.getResponseBody()) {
                    out.write(r.cuerpo());
                }
            }
        }
    }

    private static void responder(int status, String json) {
        respuesta = Respuesta.json(status, json);
    }

    private static Solicitud unicaSolicitud() {
        assertThat(solicitudes).hasSize(1);
        Solicitud s = solicitudes.get(0);
        verificarCsrf(s);
        return s;
    }

    // Double submit cookie: el header X-XSRF-TOKEN y la cookie XSRF-TOKEN deben llevar el mismo valor.
    private static void verificarCsrf(Solicitud s) {
        String header = s.header("X-XSRF-TOKEN");
        assertThat(header).isNotBlank();
        assertThat(s.header("Cookie")).isEqualTo("XSRF-TOKEN=" + header);
    }

    private static Solicitud solicitudPrivada(String metodo, String ruta) {
        Solicitud s = unicaSolicitud();
        assertThat(s.metodo()).isEqualTo(metodo);
        assertThat(s.ruta()).isEqualTo(ruta);
        assertThat(s.header("Authorization")).isEqualTo("Bearer " + TOKEN);
        return s;
    }

    // ---- Configuración ----

    @Test
    void rechazaUnaUrlSinHttps() {
        assertThatThrownBy(() -> nuevoCliente("http://127.0.0.1:8444"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("HTTPS");
        assertThat(solicitudes).isEmpty();
    }

    @Test
    void cadaLlamadaUsaUnTokenCsrfNuevo() {
        responder(200, "{\"categorias\":[],\"juegos\":[],\"ciudades\":[],\"modalidades\":[]}");
        cliente.filtros();
        cliente.filtros();
        assertThat(solicitudes).hasSize(2);
        solicitudes.forEach(BackendClientTest::verificarCsrf);
        assertThat(solicitudes.get(0).header("X-XSRF-TOKEN"))
                .isNotEqualTo(solicitudes.get(1).header("X-XSRF-TOKEN"));
    }

    // ---- Autenticación ----

    @Test
    void loginEnviaCredencialesYDevuelveElToken() {
        responder(200, """
                {"token":"abc.def.ghi","tipo":"Bearer","expiraEnSegundos":3600,"email":"ana@gamerzone.cl",
                 "nombre":"Ana","roles":["ROLE_USER"]}""");

        LoginResponse r = cliente.login("ana@gamerzone.cl", "Clave.Segura1");

        assertThat(r.token()).isEqualTo("abc.def.ghi");
        assertThat(r.expiraEnSegundos()).isEqualTo(3600);
        assertThat(r.roles()).containsExactly("ROLE_USER");
        Solicitud s = unicaSolicitud();
        assertThat(s.metodo()).isEqualTo("POST");
        assertThat(s.ruta()).isEqualTo("/api/auth/login");
        assertThat(s.header("Authorization")).isNull();
        assertThat(s.header("Content-Type")).startsWith(JSON);
        assertThat(s.header("Accept")).contains(JSON);
        assertThat(s.cuerpoTexto()).contains("\"email\":\"ana@gamerzone.cl\"", "\"password\":\"Clave.Segura1\"");
    }

    @Test
    void registrarCreaElUsuario() {
        responder(201, "{\"id\":5,\"nombre\":\"Ana\",\"email\":\"ana@gamerzone.cl\",\"rol\":\"USER\",\"activo\":true}");

        UsuarioDto u = cliente.registrar("Ana", "ana@gamerzone.cl", "Clave.Segura1");

        assertThat(u.id()).isEqualTo(5L);
        assertThat(u.rol()).isEqualTo("USER");
        Solicitud s = unicaSolicitud();
        assertThat(s.metodo()).isEqualTo("POST");
        assertThat(s.ruta()).isEqualTo("/api/auth/registro");
        assertThat(s.cuerpoTexto()).contains("\"nombre\":\"Ana\"", "\"email\":\"ana@gamerzone.cl\"");
    }

    // ---- Consultas públicas ----

    @Test
    void inicioDevuelveLasTresListas() {
        responder(200, "{\"recientes\":[" + EVENTO_RESUMEN + "],\"populares\":[],\"destacados\":[" + EVENTO_RESUMEN + "]}");

        Inicio inicio = cliente.inicio();

        assertThat(inicio.recientes()).singleElement()
                .satisfies(e -> {
                    assertThat(e.nombre()).isEqualTo("Torneo LoL");
                    assertThat(e.categoria()).isEqualTo(Categoria.ESPORTS);
                    assertThat(e.fecha()).isEqualTo(LocalDate.of(2026, 12, 5));
                    assertThat(e.hora()).isEqualTo(LocalTime.of(18, 0));
                });
        assertThat(inicio.populares()).isEmpty();
        assertThat(inicio.destacados()).hasSize(1);
        Solicitud s = unicaSolicitud();
        assertThat(s.metodo()).isEqualTo("GET");
        assertThat(s.ruta()).isEqualTo("/api/eventos/inicio");
    }

    @Test
    void filtrosDevuelveLosCatalogos() {
        responder(200, """
                {"categorias":["ESPORTS","RETRO"],"juegos":["Doom"],"ciudades":["Santiago"],
                 "modalidades":["PRESENCIAL","ONLINE"]}""");

        Filtros f = cliente.filtros();

        assertThat(f.categorias()).containsExactly(Categoria.ESPORTS, Categoria.RETRO);
        assertThat(f.modalidades()).containsExactly(Modalidad.PRESENCIAL, Modalidad.ONLINE);
        assertThat(f.juegos()).containsExactly("Doom");
        assertThat(unicaSolicitud().ruta()).isEqualTo("/api/eventos/filtros");
    }

    @Test
    void buscarEnviaTodosLosFiltrosComoParametros() {
        responder(200, "[" + EVENTO_RESUMEN + "]");

        List<EventoResumen> r = cliente.buscar("Torneo", Categoria.ESPORTS, "LoL", "Santiago",
                Modalidad.PRESENCIAL, LocalDate.of(2026, 12, 1));

        assertThat(r).hasSize(1);
        Solicitud s = unicaSolicitud();
        assertThat(s.ruta()).isEqualTo("/api/eventos");
        assertThat(s.query()).isEqualTo(
                "nombre=Torneo&categoria=ESPORTS&juego=LoL&ciudad=Santiago&modalidad=PRESENCIAL&desde=2026-12-01");
    }

    @Test
    void buscarOmiteLosFiltrosVaciosONulos() {
        responder(200, "[]");

        List<EventoResumen> r = cliente.buscar(" ", null, "", null, null, null);

        assertThat(r).isEmpty();
        Solicitud s = unicaSolicitud();
        assertThat(s.ruta()).isEqualTo("/api/eventos");
        assertThat(s.query()).isNull();
    }

    @Test
    void buscarSinNingunFiltro() {
        responder(200, "[]");

        assertThat(cliente.buscar(null, null, null, " ", null, null)).isEmpty();
        assertThat(unicaSolicitud().query()).isNull();
    }

    // ---- Llamadas privadas (con JWT) ----

    @Test
    void detalleEnviaElTokenYDevuelveElEvento() {
        responder(200, EVENTO_DETALLE);

        EventoDetalle d = cliente.detalle(7, TOKEN);

        assertThat(d.id()).isEqualTo(7L);
        assertThat(d.modalidad()).isEqualTo(Modalidad.ONLINE);
        assertThat(d.comunidad().promedioEstrellas()).isEqualTo(4.5);
        assertThat(d.comunidad().miValoracion()).isEqualTo(5);
        solicitudPrivada("GET", "/api/eventos/7");
    }

    @Test
    void perfilExistenteSeDevuelve() {
        responder(200, PERFIL);

        Optional<PerfilDto> p = cliente.perfil(TOKEN);

        assertThat(p).isPresent();
        assertThat(p.get().gamertag()).isEqualTo("NeoGamer");
        assertThat(p.get().notificarCorreo()).isTrue();
        solicitudPrivada("GET", "/api/perfil");
    }

    @Test
    void perfilInexistenteDevuelveVacio() {
        respuesta = new Respuesta(404, null, new byte[0]);

        assertThat(cliente.perfil(TOKEN)).isEmpty();
        solicitudPrivada("GET", "/api/perfil");
    }

    @Test
    void perfilConSesionExpiradaLanzaError() {
        responder(401, "{\"status\":401,\"error\":\"Unauthorized\",\"mensaje\":\"Token inválido\"}");

        assertThatThrownBy(() -> cliente.perfil(TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(401);
                    assertThat(e.noAutorizado()).isTrue();
                    assertThat(e.getMessage()).isEqualTo("Credenciales inválidas o sesión expirada");
                });
    }

    @Test
    void guardarPerfilEnviaLosDatos() {
        responder(200, PERFIL);
        PerfilDto perfil = new PerfilDto("NeoGamer", "avatar1", List.of("Doom"), true, false, true);

        PerfilDto guardado = cliente.guardarPerfil(perfil, TOKEN);

        assertThat(guardado).isEqualTo(perfil);
        Solicitud s = solicitudPrivada("PUT", "/api/perfil");
        assertThat(s.header("Content-Type")).startsWith(JSON);
        assertThat(s.cuerpoTexto()).contains("\"gamertag\":\"NeoGamer\"", "\"notificarRecordatorios\":true");
    }

    @Test
    void usuariosDevuelveLaListaDelAdministrador() {
        responder(200, """
                [{"id":1,"nombre":"Admin","email":"admin@gamerzone.cl","rol":"ADMIN","activo":true},
                 {"id":2,"nombre":"Ana","email":"ana@gamerzone.cl","rol":"USER","activo":true}]""");

        List<UsuarioDto> usuarios = cliente.usuarios(TOKEN);

        assertThat(usuarios).extracting(UsuarioDto::rol).containsExactly("ADMIN", "USER");
        solicitudPrivada("GET", "/api/admin/usuarios");
    }

    @Test
    void publicarEnviaElEventoNuevo() {
        responder(201, EVENTO_DETALLE);
        EventoNuevo nuevo = new EventoNuevo("LAN Retro", "Clásicos", "Juegos de los 90", Categoria.RETRO, "Doom",
                Modalidad.ONLINE, LocalDate.of(2026, 12, 10), LocalTime.of(20, 0), "Valparaíso", null,
                "https://www.twitch.tv/gamerzone");

        EventoDetalle d = cliente.publicar(nuevo, TOKEN);

        assertThat(d.nombre()).isEqualTo("LAN Retro");
        Solicitud s = solicitudPrivada("POST", "/api/eventos");
        assertThat(s.cuerpoTexto()).contains("\"categoria\":\"RETRO\"", "\"fecha\":\"2026-12-10\"",
                "\"modalidad\":\"ONLINE\"");
    }

    @Test
    void agregarFotoEnviaMultipartConNombreFijo() {
        responder(201, "{\"id\":3,\"descripcion\":\"Escenario\"}");
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

        Foto f = cliente.agregarFoto(7, png, "Escenario", TOKEN);

        assertThat(f.id()).isEqualTo(3L);
        Solicitud s = solicitudPrivada("POST", "/api/eventos/7/fotos");
        assertThat(s.header("Content-Type")).startsWith("multipart/form-data");
        String cuerpo = new String(s.cuerpo(), StandardCharsets.ISO_8859_1);
        assertThat(cuerpo).contains("name=\"archivo\"; filename=\"foto\"", "name=\"descripcion\"", "Escenario",
                new String(png, StandardCharsets.ISO_8859_1));
    }

    @Test
    void fotoReenviaLaImagenConSuTipo() {
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x10};
        respuesta = new Respuesta(200, "image/jpeg", jpg);

        ResponseEntity<byte[]> r = cliente.foto(7, 3, TOKEN);

        assertThat(r.getStatusCode().value()).isEqualTo(200);
        assertThat(r.getHeaders().getContentType()).hasToString("image/jpeg");
        assertThat(r.getBody()).isEqualTo(jpg);
        Solicitud s = solicitudPrivada("GET", "/api/eventos/7/fotos/3");
        assertThat(s.header("Accept")).contains("image/jpeg", "image/png");
    }

    @Test
    void agregarVideoEnviaLaUrl() {
        responder(201, "{\"youtubeId\":\"dQw4w9WgXcQ\",\"titulo\":\"Final\"}");

        Video v = cliente.agregarVideo(7, new VideoRequest("https://youtu.be/dQw4w9WgXcQ", "Final"), TOKEN);

        assertThat(v.youtubeId()).isEqualTo("dQw4w9WgXcQ");
        Solicitud s = solicitudPrivada("POST", "/api/eventos/7/videos");
        assertThat(s.cuerpoTexto()).contains("\"url\":\"https://youtu.be/dQw4w9WgXcQ\"", "\"titulo\":\"Final\"");
    }

    @Test
    void comentarEnviaElTexto() {
        respuesta = new Respuesta(201, null, new byte[0]);

        cliente.comentar(7, "¡Buen evento!", TOKEN);

        Solicitud s = solicitudPrivada("POST", "/api/eventos/7/comentarios");
        assertThat(s.cuerpoTexto()).contains("\"texto\":\"¡Buen evento!\"");
    }

    @Test
    void valorarEnviaLasEstrellas() {
        respuesta = new Respuesta(204, null, new byte[0]);

        cliente.valorar(7, 4, TOKEN);

        Solicitud s = solicitudPrivada("PUT", "/api/eventos/7/valoracion");
        assertThat(s.cuerpoTexto()).contains("\"estrellas\":4");
    }

    @Test
    void compartirEnviaDestinoYMensaje() {
        respuesta = new Respuesta(201, null, new byte[0]);

        cliente.compartir(7, Destino.WHATSAPP, "Vamos todos", TOKEN);

        Solicitud s = solicitudPrivada("POST", "/api/eventos/7/compartir");
        assertThat(s.cuerpoTexto()).contains("\"destino\":\"WHATSAPP\"", "\"mensaje\":\"Vamos todos\"");
    }

    @Test
    void compartidosDevuelveLaLista() {
        responder(200, """
                [{"eventoId":7,"evento":"LAN Retro","autor":"Ana","mensaje":"Vamos todos",
                  "creado":"2026-11-20T15:30:00Z"}]""");

        List<Compartido> c = cliente.compartidos(TOKEN);

        assertThat(c).singleElement().satisfies(x -> {
            assertThat(x.eventoId()).isEqualTo(7L);
            assertThat(x.creado()).hasToString("2026-11-20T15:30:00Z");
        });
        solicitudPrivada("GET", "/api/eventos/compartidos");
    }

    // ---- Experiencia 3: reportes, gestión de usuarios y moderación ----

    @Test
    @DisplayName("Reportar un comentario hace POST al recurso de reporte con el token")
    void reportarComentarioEnviaElReporteConElToken() {
        // Arrange
        respuesta = new Respuesta(204, null, new byte[0]);

        // Act
        cliente.reportarComentario(7, 3, TOKEN);

        // Assert
        Solicitud s = solicitudPrivada("POST", "/api/eventos/7/comentarios/3/reporte");
        assertThat(s.cuerpo()).isEmpty();
    }

    @Test
    @DisplayName("Crear usuario envía nombre (con tildes y apóstrofo), correo y rol")
    void crearUsuarioEnviaLosDatosYElRol() {
        // Arrange
        responder(201, "{\"id\":9,\"nombre\":\"María José O'Ryan\",\"email\":\"mj@correo.cl\",\"rol\":\"ADMIN\",\"activo\":true}");

        // Act
        UsuarioDto u = cliente.crearUsuario(
                new ApiDtos.CrearUsuarioRequest("María José O'Ryan", "mj@correo.cl", "Clave2026", "ADMIN"), TOKEN);

        // Assert
        assertThat(u.id()).isEqualTo(9L);
        assertThat(u.nombre()).isEqualTo("María José O'Ryan");
        Solicitud s = solicitudPrivada("POST", "/api/admin/usuarios");
        assertThat(s.header("Content-Type")).startsWith(JSON);
        assertThat(s.cuerpoTexto()).contains("\"nombre\":\"María José O'Ryan\"", "\"email\":\"mj@correo.cl\"",
                "\"rol\":\"ADMIN\"");
    }

    @Test
    @DisplayName("Cambiar rol hace PUT solo con el rol nuevo")
    void cambiarRolEnviaElNuevoRol() {
        // Arrange
        responder(200, "{\"id\":2,\"nombre\":\"Ana\",\"email\":\"ana@gamerzone.cl\",\"rol\":\"ADMIN\",\"activo\":true}");

        // Act
        UsuarioDto u = cliente.cambiarRol(2, "ADMIN", TOKEN);

        // Assert
        assertThat(u.rol()).isEqualTo("ADMIN");
        Solicitud s = solicitudPrivada("PUT", "/api/admin/usuarios/2/rol");
        assertThat(s.cuerpoTexto()).isEqualTo("{\"rol\":\"ADMIN\"}");
    }

    @Test
    @DisplayName("Cambiar estado hace PUT con el campo activo")
    void cambiarEstadoEnviaSiLaCuentaQuedaActiva() {
        // Arrange
        responder(200, "{\"id\":2,\"nombre\":\"Ana\",\"email\":\"ana@gamerzone.cl\",\"rol\":\"USER\",\"activo\":false}");

        // Act
        UsuarioDto u = cliente.cambiarEstado(2, false, TOKEN);

        // Assert
        assertThat(u.activo()).isFalse();
        Solicitud s = solicitudPrivada("PUT", "/api/admin/usuarios/2/estado");
        assertThat(s.cuerpoTexto()).isEqualTo("{\"activo\":false}");
    }

    @Test
    @DisplayName("Ética: el rechazo de la API a desactivar la propia cuenta llega con su motivo")
    void cambiarEstadoDeLaPropiaCuentaRechazadoMuestraElMotivo() {
        // Arrange
        responder(400, "{\"status\":400,\"error\":\"Bad Request\",\"mensaje\":\"No puedes desactivar tu propia cuenta\"}");

        // Act y Assert
        assertThatThrownBy(() -> cliente.cambiarEstado(1, false, TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(400);
                    assertThat(e.getMessage()).isEqualTo("No puedes desactivar tu propia cuenta");
                });
    }

    @Test
    @DisplayName("La lista de moderación conserva el texto original sin interpretarlo")
    void comentariosParaModerarDevuelveLaLista() {
        // Arrange
        responder(200, """
                [{"id":5,"eventoId":7,"evento":"LAN Retro","autor":"Diego","texto":"<script>x</script>",
                  "estado":"OCULTO","motivo":"Ofensivo","reportes":3,"creado":"2026-11-20T15:30:00Z"}]""");

        // Act
        List<ApiDtos.ComentarioModeracion> c = cliente.comentariosParaModerar(TOKEN);

        // Assert
        assertThat(c).singleElement().satisfies(x -> {
            assertThat(x.estado()).isEqualTo("OCULTO");
            assertThat(x.reportes()).isEqualTo(3);
            assertThat(x.texto()).isEqualTo("<script>x</script>");
            assertThat(x.creado()).hasToString("2026-11-20T15:30:00Z");
        });
        solicitudPrivada("GET", "/api/admin/comentarios");
    }

    @Test
    @DisplayName("Moderar hace PUT con estado y motivo")
    void moderarEnviaEstadoYMotivo() {
        // Arrange
        responder(200, """
                {"id":5,"eventoId":7,"evento":"LAN Retro","autor":"Diego","texto":"x","estado":"OCULTO",
                 "motivo":"Ofensivo","reportes":3,"creado":"2026-11-20T15:30:00Z"}""");

        // Act
        ApiDtos.ComentarioModeracion c = cliente.moderar(5, "OCULTO", "Ofensivo", TOKEN);

        // Assert
        assertThat(c.motivo()).isEqualTo("Ofensivo");
        Solicitud s = solicitudPrivada("PUT", "/api/admin/comentarios/5");
        assertThat(s.cuerpoTexto()).contains("\"estado\":\"OCULTO\"", "\"motivo\":\"Ofensivo\"");
    }

    // ---- EFT: renovación y revocación del JWT ----

    private static final String LOGIN_RENOVADO = """
            {"token":"jwt-renovado","tipo":"Bearer","expiraEnSegundos":900,"email":"ana@gamerzone.cl",
             "nombre":"Ana","roles":["USER"]}""";

    @Test
    @DisplayName("Renovar hace POST con el token actual y devuelve el token nuevo con su vigencia")
    void renovarEnviaElTokenActual() {
        // Arrange
        responder(200, LOGIN_RENOVADO);

        // Act
        LoginResponse r = cliente.renovar(TOKEN);

        // Assert
        assertThat(r.token()).isEqualTo("jwt-renovado");
        assertThat(r.expiraEnSegundos()).isEqualTo(900);
        assertThat(r.roles()).containsExactly("USER");
        Solicitud s = solicitudPrivada("POST", "/api/auth/renovar");
        assertThat(s.cuerpo()).isEmpty();
    }

    @Test
    @DisplayName("Renovar un token revocado (401) lanza un error de sesión expirada")
    void renovarTokenRevocadoLanzaError() {
        // Arrange
        responder(401, "{\"status\":401,\"error\":\"Unauthorized\",\"mensaje\":\"Token revocado\"}");

        // Act y Assert
        assertThatThrownBy(() -> cliente.renovar(TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.noAutorizado()).isTrue();
                    assertThat(e.getMessage()).isEqualTo("Credenciales inválidas o sesión expirada");
                });
    }

    @Test
    @DisplayName("Logout hace POST sin cuerpo con el token que se debe revocar")
    void logoutRevocaElToken() {
        // Arrange
        respuesta = new Respuesta(204, null, new byte[0]);

        // Act
        cliente.logout(TOKEN);

        // Assert
        Solicitud s = solicitudPrivada("POST", "/api/auth/logout");
        assertThat(s.cuerpo()).isEmpty();
    }

    @Test
    @DisplayName("Logout con la API caída informa el error para que el cierre de sesión lo registre")
    void logoutConErrorLanzaExcepcion() {
        // Arrange
        responder(500, "{\"status\":500,\"error\":\"x\",\"mensaje\":\"detalle interno\"}");

        // Act y Assert
        assertThatThrownBy(() -> cliente.logout(TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(500);
                    assertThat(e.getMessage()).isEqualTo("Ocurrió un error al comunicarse con el servicio");
                });
    }

    // ---- EFT: portal de empresas y publicidad ----

    private static final String MARCA = """
            {"id":5,"nombre":"NovaGear","mensaje":"Periféricos para competir","oferta":"20% dcto.","tema":2,
             "sitioWeb":"https://novagear.cl","secciones":["INICIO","BUSQUEDA"],"eventos":[1,7],"activa":true}""";

    private static MarcaRequest marcaRequest() {
        return new MarcaRequest("NovaGear", "Periféricos para competir", "20% dcto.", 2, "https://novagear.cl",
                new LinkedHashSet<>(List.of("INICIO", "BUSQUEDA")), new LinkedHashSet<>(List.of(1L, 7L)), true);
    }

    @Test
    @DisplayName("Registrar empresa hace POST público (sin token) con nombre, correo y contraseña")
    void registrarEmpresaEnviaLosDatos() {
        // Arrange
        responder(201, "{\"id\":8,\"nombre\":\"Byte & Co.\",\"email\":\"contacto@byte.cl\",\"rol\":\"EMPRESA\",\"activo\":true}");

        // Act
        UsuarioDto u = cliente.registrarEmpresa("Byte & Co.", "contacto@byte.cl", "Marca2026");

        // Assert
        assertThat(u.rol()).isEqualTo("EMPRESA");
        Solicitud s = unicaSolicitud();
        assertThat(s.metodo()).isEqualTo("POST");
        assertThat(s.ruta()).isEqualTo("/api/auth/registro-empresa");
        assertThat(s.header("Authorization")).isNull();
        assertThat(s.header("Content-Type")).startsWith(JSON);
        assertThat(s.cuerpoTexto()).contains("\"nombre\":\"Byte & Co.\"", "\"email\":\"contacto@byte.cl\"",
                "\"password\":\"Marca2026\"");
    }

    @Test
    @DisplayName("Registrar una empresa con correo duplicado (409) entrega el motivo de la API")
    void registrarEmpresaDuplicada() {
        // Arrange
        responder(409, "{\"status\":409,\"error\":\"Conflict\",\"mensaje\":\"El correo ya está registrado\"}");

        // Act y Assert
        assertThatThrownBy(() -> cliente.registrarEmpresa("NovaGear", "marca@novagear.cl", "Marca2026"))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(409);
                    assertThat(e.getMessage()).isEqualTo("El correo ya está registrado");
                });
    }

    @Test
    @DisplayName("La publicidad se pide sin token y con la sección como parámetro")
    void publicidadEnviaLaSeccion() {
        // Arrange
        responder(200, """
                [{"marca":"NovaGear","mensaje":"Periféricos para competir","oferta":null,"tema":1,"sitioWeb":null}]""");

        // Act
        List<Publicidad> avisos = cliente.publicidad("DETALLE_EVENTO");

        // Assert
        assertThat(avisos).singleElement().satisfies(p -> {
            assertThat(p.marca()).isEqualTo("NovaGear");
            assertThat(p.oferta()).isNull();
            assertThat(p.tema()).isEqualTo(1);
        });
        Solicitud s = unicaSolicitud();
        assertThat(s.metodo()).isEqualTo("GET");
        assertThat(s.ruta()).isEqualTo("/api/publicidad");
        assertThat(s.query()).isEqualTo("seccion=DETALLE_EVENTO");
        assertThat(s.header("Authorization")).isNull();
    }

    @Test
    @DisplayName("Las marcas presentes en un evento se piden por su id, sin token")
    void marcasEnEventoUsaElId() {
        // Arrange
        responder(200, """
                [{"marca":"PixelFuel","mensaje":"Bebida oficial","oferta":"2x1","tema":3,"sitioWeb":"https://pixelfuel.cl"}]""");

        // Act
        List<Publicidad> marcas = cliente.marcasEnEvento(7);

        // Assert
        assertThat(marcas).extracting(Publicidad::marca).containsExactly("PixelFuel");
        Solicitud s = unicaSolicitud();
        assertThat(s.metodo()).isEqualTo("GET");
        assertThat(s.ruta()).isEqualTo("/api/publicidad/eventos/7");
        assertThat(s.header("Authorization")).isNull();
    }

    @Test
    @DisplayName("Mis marcas hace GET con el token de la empresa")
    void misMarcasDevuelveLasMarcasDeLaEmpresa() {
        // Arrange
        responder(200, "[" + MARCA + "]");

        // Act
        List<Marca> marcas = cliente.misMarcas(TOKEN);

        // Assert
        assertThat(marcas).singleElement().satisfies(m -> {
            assertThat(m.id()).isEqualTo(5L);
            assertThat(m.secciones()).containsExactlyInAnyOrder("INICIO", "BUSQUEDA");
            assertThat(m.eventos()).containsExactly(1L, 7L);
            assertThat(m.activa()).isTrue();
        });
        solicitudPrivada("GET", "/api/empresa/marcas");
    }

    @Test
    @DisplayName("Crear marca hace POST con el JSON de la marca y el token")
    void crearMarcaEnviaLaMarca() {
        // Arrange
        responder(201, MARCA);

        // Act
        Marca m = cliente.crearMarca(marcaRequest(), TOKEN);

        // Assert
        assertThat(m.nombre()).isEqualTo("NovaGear");
        Solicitud s = solicitudPrivada("POST", "/api/empresa/marcas");
        assertThat(s.header("Content-Type")).startsWith(JSON);
        assertThat(s.cuerpoTexto()).contains("\"nombre\":\"NovaGear\"", "\"tema\":2",
                "\"sitioWeb\":\"https://novagear.cl\"", "\"secciones\":[\"INICIO\",\"BUSQUEDA\"]", "\"eventos\":[1,7]",
                "\"activa\":true");
    }

    @Test
    @DisplayName("Actualizar marca hace PUT al recurso de la marca con el token")
    void actualizarMarcaEnviaLosCambios() {
        // Arrange
        responder(200, MARCA);

        // Act
        Marca m = cliente.actualizarMarca(5, marcaRequest(), TOKEN);

        // Assert
        assertThat(m.id()).isEqualTo(5L);
        Solicitud s = solicitudPrivada("PUT", "/api/empresa/marcas/5");
        assertThat(s.cuerpoTexto()).contains("\"mensaje\":\"Periféricos para competir\"", "\"oferta\":\"20% dcto.\"");
    }

    // Seguridad (IDOR): editar la marca de otra empresa llega como 404 genérico, sin detalles de la API.
    @Test
    @DisplayName("Seguridad: actualizar una marca ajena (404) entrega un mensaje genérico")
    void actualizarMarcaAjenaDa404() {
        // Arrange
        responder(404, "{\"status\":404,\"error\":\"Not Found\",\"mensaje\":\"La marca 9 es de otra empresa\"}");

        // Act y Assert
        assertThatThrownBy(() -> cliente.actualizarMarca(9, marcaRequest(), TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(404);
                    assertThat(e.getMessage()).isEqualTo("Recurso no encontrado");
                });
    }

    // ---- Traducción de errores ----

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            401 | Credenciales inválidas o sesión expirada
            403 | No tienes permisos para este recurso
            404 | Recurso no encontrado
            429 | Demasiados intentos fallidos. Intenta de nuevo en 15 minutos
            500 | Ocurrió un error al comunicarse con el servicio
            """)
    void erroresHttpSeTraducenAMensajesGenericos(int status, String mensaje) {
        // El detalle que envíe la API en estos casos no se muestra al usuario.
        responder(status, "{\"status\":" + status + ",\"error\":\"x\",\"mensaje\":\"detalle interno\"}");

        assertThatThrownBy(() -> cliente.detalle(1, TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(status);
                    assertThat(e.getMessage()).isEqualTo(mensaje);
                });
        verificarCsrf(solicitudes.get(0));
    }

    @ParameterizedTest
    @CsvSource({"400", "409", "413"})
    void erroresDeValidacionMuestranElMotivoDeLaApi(int status) {
        responder(status, "{\"status\":" + status
                + ",\"error\":\"Bad Request\",\"mensaje\":\"Solo se aceptan imágenes JPG o PNG\"}");

        assertThatThrownBy(() -> cliente.agregarFoto(7, new byte[] {1}, "x", TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(status);
                    assertThat(e.getMessage()).isEqualTo("Solo se aceptan imágenes JPG o PNG");
                });
    }

    @Test
    void validacionGenericaUsaElMensajePorDefecto() {
        responder(400, "{\"status\":400,\"error\":\"Bad Request\",\"mensaje\":\"Datos de entrada inválidos\"}");

        assertThatThrownBy(() -> cliente.registrar("A", "no-es-correo", "x"))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(400);
                    assertThat(e.getMessage()).isEqualTo("Los datos enviados no son válidos");
                });
    }

    @Test
    void validacionConMensajeDemasiadoLargoUsaElMensajePorDefecto() {
        responder(400, "{\"status\":400,\"error\":\"Bad Request\",\"mensaje\":\"" + "x".repeat(151) + "\"}");

        assertThatThrownBy(() -> cliente.registrar("A", "a@b.cl", "x"))
                .isInstanceOfSatisfying(BackendException.class,
                        e -> assertThat(e.getMessage()).isEqualTo("Los datos enviados no son válidos"));
    }

    @Test
    void validacionSinMensajeUsaElMensajePorDefecto() {
        responder(413, "{\"status\":413,\"error\":\"Payload Too Large\",\"mensaje\":\" \"}");

        assertThatThrownBy(() -> cliente.agregarFoto(7, new byte[] {1}, "x", TOKEN))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(413);
                    assertThat(e.getMessage()).isEqualTo("Ocurrió un error al comunicarse con el servicio");
                });
    }

    @Test
    void validacionConCuerpoIlegibleUsaElMensajePorDefecto() {
        respuesta = new Respuesta(400, JSON, "esto no es JSON".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> cliente.login("a@b.cl", "x"))
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(400);
                    assertThat(e.getMessage()).isEqualTo("Los datos enviados no son válidos");
                });
    }

    @Test
    void servicioCaidoDevuelve503() throws Exception {
        int puertoLibre;
        try (ServerSocket s = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            puertoLibre = s.getLocalPort();
        }
        BackendClient sinServicio = nuevoCliente("https://127.0.0.1:" + puertoLibre);

        assertThatThrownBy(sinServicio::inicio)
                .isInstanceOfSatisfying(BackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(503);
                    assertThat(e.getMessage()).isEqualTo("El servicio no está disponible en este momento");
                });
    }
}
