package cl.duoc.eventosgamer.backend;

import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.security.KeyStore;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

import cl.duoc.eventosgamer.backend.ApiDtos.CambioEstadoRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.CambioRolRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.ComentarioModeracion;
import cl.duoc.eventosgamer.backend.ApiDtos.ComentarioRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.CrearUsuarioRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.ModerarRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.Compartido;
import cl.duoc.eventosgamer.backend.ApiDtos.CompartirRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoDetalle;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoNuevo;
import cl.duoc.eventosgamer.backend.ApiDtos.EventoResumen;
import cl.duoc.eventosgamer.backend.ApiDtos.Filtros;
import cl.duoc.eventosgamer.backend.ApiDtos.Foto;
import cl.duoc.eventosgamer.backend.ApiDtos.Inicio;
import cl.duoc.eventosgamer.backend.ApiDtos.LoginRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.LoginResponse;
import cl.duoc.eventosgamer.backend.ApiDtos.Marca;
import cl.duoc.eventosgamer.backend.ApiDtos.MarcaRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.Publicidad;
import cl.duoc.eventosgamer.backend.ApiDtos.RegistroEmpresaRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.PerfilDto;
import cl.duoc.eventosgamer.backend.ApiDtos.RegistroRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.UsuarioDto;
import cl.duoc.eventosgamer.backend.ApiDtos.ValoracionRequest;
import cl.duoc.eventosgamer.backend.ApiDtos.Video;
import cl.duoc.eventosgamer.backend.ApiDtos.VideoRequest;
import cl.duoc.eventosgamer.model.Categoria;
import cl.duoc.eventosgamer.model.Destino;
import cl.duoc.eventosgamer.model.Modalidad;

// Cliente HTTPS de la API backend. El token JWT se envía en el header Authorization de cada llamada privada.
@Component
public class BackendClient {

    private static final String CSRF_HEADER = "X-XSRF-TOKEN";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";

    private final RestClient http;

    public BackendClient(@Value("${backend.url}") String baseUrl,
                         @Value("${backend.truststore}") Resource truststore,
                         @Value("${backend.truststore-password}") String truststorePassword) throws Exception {
        if (!baseUrl.startsWith("https://")) {
            throw new IllegalStateException("backend.url debe usar HTTPS");
        }
        HttpClient cliente = HttpClient.newBuilder()
                .sslContext(contextoTls(truststore, truststorePassword))
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.http = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(cliente))
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .requestInterceptor(BackendClient::tokenCsrf)
                .build();
    }

    // CSRF de la API ("double submit cookie"): cada llamada envía un valor aleatorio nuevo (UUID con SecureRandom)
    // en la cookie XSRF-TOKEN y en el header X-XSRF-TOKEN; la API verifica que ambos coincidan.
    private static ClientHttpResponse tokenCsrf(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        String token = UUID.randomUUID().toString();
        request.getHeaders().set(CSRF_HEADER, token);
        request.getHeaders().set(HttpHeaders.COOKIE, CSRF_COOKIE + "=" + token);
        return execution.execute(request, body);
    }

    // Solo se confía en el certificado del backend (truststore propio), no se desactiva la validación TLS.
    private static SSLContext contextoTls(Resource truststore, String password) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = truststore.getInputStream()) {
            ks.load(in, password.toCharArray());
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext ctx = SSLContext.getInstance("TLSv1.3");
        ctx.init(null, tmf.getTrustManagers(), null);
        return ctx;
    }

    public LoginResponse login(String email, String password) {
        return llamar(() -> http.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(email, password))
                .retrieve().body(LoginResponse.class));
    }

    public UsuarioDto registrar(String nombre, String email, String password) {
        return llamar(() -> http.post().uri("/api/auth/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new RegistroRequest(nombre, email, password))
                .retrieve().body(UsuarioDto.class));
    }

    public Inicio inicio() {
        return llamar(() -> http.get().uri("/api/eventos/inicio").retrieve().body(Inicio.class));
    }

    public Filtros filtros() {
        return llamar(() -> http.get().uri("/api/eventos/filtros").retrieve().body(Filtros.class));
    }

    public List<EventoResumen> buscar(String nombre, Categoria categoria, String juego, String ciudad,
                                      Modalidad modalidad, LocalDate desde) {
        return llamar(() -> http.get().uri(b -> {
                    UriBuilder u = b.path("/api/eventos");
                    if (nombre != null && !nombre.isBlank()) u.queryParam("nombre", nombre);
                    if (categoria != null) u.queryParam("categoria", categoria);
                    if (juego != null && !juego.isBlank()) u.queryParam("juego", juego);
                    if (ciudad != null && !ciudad.isBlank()) u.queryParam("ciudad", ciudad);
                    if (modalidad != null) u.queryParam("modalidad", modalidad);
                    if (desde != null) u.queryParam("desde", desde);
                    return u.build();
                })
                .retrieve().body(new ParameterizedTypeReference<List<EventoResumen>>() { }));
    }

    public EventoDetalle detalle(long id, String token) {
        return llamar(() -> http.get().uri("/api/eventos/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().body(EventoDetalle.class));
    }

    public Optional<PerfilDto> perfil(String token) {
        return llamar(() -> Optional.ofNullable(http.get().uri("/api/perfil")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange((req, res) -> res.getStatusCode().value() == 404 ? null
                        : res.getStatusCode().is2xxSuccessful() ? res.bodyTo(PerfilDto.class)
                        : error(res.getStatusCode().value()))));
    }

    public PerfilDto guardarPerfil(PerfilDto perfil, String token) {
        return llamar(() -> http.put().uri("/api/perfil")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(perfil)
                .retrieve().body(PerfilDto.class));
    }

    public List<UsuarioDto> usuarios(String token) {
        return llamar(() -> http.get().uri("/api/admin/usuarios")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().body(new ParameterizedTypeReference<List<UsuarioDto>>() { }));
    }

    // ---- Sumativa 2 ----

    public EventoDetalle publicar(EventoNuevo evento, String token) {
        return llamar(() -> http.post().uri("/api/eventos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(evento)
                .retrieve().body(EventoDetalle.class));
    }

    public Foto agregarFoto(long eventoId, byte[] contenido, String descripcion, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", new ArchivoSubido(contenido));
        partes.add("descripcion", descripcion);
        return llamar(() -> http.post().uri("/api/eventos/{id}/fotos", eventoId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .retrieve().body(Foto.class));
    }

    // La foto se pide a la API con el token del usuario y se reenvía al navegador (la API no se expone).
    public ResponseEntity<byte[]> foto(long eventoId, long fotoId, String token) {
        return llamar(() -> http.get().uri("/api/eventos/{id}/fotos/{fotoId}", eventoId, fotoId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .accept(MediaType.IMAGE_JPEG, MediaType.IMAGE_PNG)
                .retrieve().toEntity(byte[].class));
    }

    public Video agregarVideo(long eventoId, VideoRequest video, String token) {
        return llamar(() -> http.post().uri("/api/eventos/{id}/videos", eventoId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(video)
                .retrieve().body(Video.class));
    }

    public void comentar(long eventoId, String texto, String token) {
        llamar(() -> http.post().uri("/api/eventos/{id}/comentarios", eventoId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ComentarioRequest(texto))
                .retrieve().toBodilessEntity());
    }

    public void valorar(long eventoId, int estrellas, String token) {
        llamar(() -> http.put().uri("/api/eventos/{id}/valoracion", eventoId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ValoracionRequest(estrellas))
                .retrieve().toBodilessEntity());
    }

    public void compartir(long eventoId, Destino destino, String mensaje, String token) {
        llamar(() -> http.post().uri("/api/eventos/{id}/compartir", eventoId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CompartirRequest(destino, mensaje))
                .retrieve().toBodilessEntity());
    }

    public List<Compartido> compartidos(String token) {
        return llamar(() -> http.get().uri("/api/eventos/compartidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().body(new ParameterizedTypeReference<List<Compartido>>() { }));
    }

    // ---- Experiencia 3 ----

    public void reportarComentario(long eventoId, long comentarioId, String token) {
        llamar(() -> http.post().uri("/api/eventos/{id}/comentarios/{cid}/reporte", eventoId, comentarioId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().toBodilessEntity());
    }

    public UsuarioDto crearUsuario(CrearUsuarioRequest usuario, String token) {
        return llamar(() -> http.post().uri("/api/admin/usuarios")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(usuario)
                .retrieve().body(UsuarioDto.class));
    }

    public UsuarioDto cambiarRol(long id, String rol, String token) {
        return llamar(() -> http.put().uri("/api/admin/usuarios/{id}/rol", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CambioRolRequest(rol))
                .retrieve().body(UsuarioDto.class));
    }

    public UsuarioDto cambiarEstado(long id, boolean activo, String token) {
        return llamar(() -> http.put().uri("/api/admin/usuarios/{id}/estado", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CambioEstadoRequest(activo))
                .retrieve().body(UsuarioDto.class));
    }

    public List<ComentarioModeracion> comentariosParaModerar(String token) {
        return llamar(() -> http.get().uri("/api/admin/comentarios")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().body(new ParameterizedTypeReference<List<ComentarioModeracion>>() { }));
    }

    public ComentarioModeracion moderar(long id, String estado, String motivo, String token) {
        return llamar(() -> http.put().uri("/api/admin/comentarios/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ModerarRequest(estado, motivo))
                .retrieve().body(ComentarioModeracion.class));
    }

    // ---- EFT: renovación y revocación del JWT ----

    public LoginResponse renovar(String token) {
        return llamar(() -> http.post().uri("/api/auth/renovar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().body(LoginResponse.class));
    }

    public void logout(String token) {
        llamar(() -> http.post().uri("/api/auth/logout")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().toBodilessEntity());
    }

    // ---- EFT: portal de empresas ----

    public UsuarioDto registrarEmpresa(String nombre, String email, String password) {
        return llamar(() -> http.post().uri("/api/auth/registro-empresa")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new RegistroEmpresaRequest(nombre, email, password))
                .retrieve().body(UsuarioDto.class));
    }

    public List<Publicidad> publicidad(String seccion) {
        return llamar(() -> http.get().uri(b -> b.path("/api/publicidad").queryParam("seccion", seccion).build())
                .retrieve().body(new ParameterizedTypeReference<List<Publicidad>>() { }));
    }

    public List<Publicidad> marcasEnEvento(long eventoId) {
        return llamar(() -> http.get().uri("/api/publicidad/eventos/{id}", eventoId)
                .retrieve().body(new ParameterizedTypeReference<List<Publicidad>>() { }));
    }

    public List<Marca> misMarcas(String token) {
        return llamar(() -> http.get().uri("/api/empresa/marcas")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().body(new ParameterizedTypeReference<List<Marca>>() { }));
    }

    public Marca crearMarca(MarcaRequest marca, String token) {
        return llamar(() -> http.post().uri("/api/empresa/marcas")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(marca)
                .retrieve().body(Marca.class));
    }

    public Marca actualizarMarca(long id, MarcaRequest marca, String token) {
        return llamar(() -> http.put().uri("/api/empresa/marcas/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(marca)
                .retrieve().body(Marca.class));
    }

    // Parte de archivo del multipart: el nombre es fijo, el original del usuario no se reenvía.
    private static final class ArchivoSubido extends ByteArrayResource {

        ArchivoSubido(byte[] contenido) {
            super(contenido);
        }

        @Override
        public String getFilename() {
            return "foto";
        }

        @Override
        public boolean equals(Object other) {
            return super.equals(other);
        }

        @Override
        public int hashCode() {
            return super.hashCode();
        }
    }

    private static <T> T error(int status) {
        throw new BackendException(status, mensaje(status));
    }

    // Traduce errores HTTP y de conexión a mensajes genéricos (sin exponer detalles del backend).
    private static <T> T llamar(Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (HttpStatusCodeException e) {
            int status = e.getStatusCode().value();
            throw new BackendException(status, mensajeDeValidacion(e).orElse(mensaje(status)));
        } catch (ResourceAccessException e) {
            throw new BackendException(503, "El servicio no está disponible en este momento");
        }
    }

    private record ErrorApi(int status, String error, String mensaje) {
    }

    // En errores de validación o conflicto (400, 409 y 413) se muestra el motivo que da la API (textos fijos escritos por nosotros,
    // nunca trazas). Para el resto de los errores se usa un mensaje genérico.
    private static Optional<String> mensajeDeValidacion(HttpStatusCodeException e) {
        int status = e.getStatusCode().value();
        if (status != 400 && status != 409 && status != 413) {
            return Optional.empty();
        }
        try {
            ErrorApi error = e.getResponseBodyAs(ErrorApi.class);
            return Optional.ofNullable(error).map(ErrorApi::mensaje)
                    .filter(m -> !m.isBlank() && m.length() <= 150 && !"Datos de entrada inválidos".equals(m));
        } catch (RuntimeException ignorada) {
            return Optional.empty();
        }
    }

    private static String mensaje(int status) {
        return switch (status) {
            case 400 -> "Los datos enviados no son válidos";
            case 401 -> "Credenciales inválidas o sesión expirada";
            case 403 -> "No tienes permisos para este recurso";
            case 404 -> "Recurso no encontrado";
            case 409 -> "El dato ya existe";
            case 429 -> "Demasiados intentos fallidos. Intenta de nuevo en 15 minutos";
            default -> "Ocurrió un error al comunicarse con el servicio";
        };
    }
}
