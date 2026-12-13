package cl.duoc.eventosgamer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;

import cl.duoc.eventosgamer.api.model.Rol;
import cl.duoc.eventosgamer.api.model.Usuario;
import cl.duoc.eventosgamer.api.repository.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
class EventosGamerApiApplicationTests {

    // Cliente de pruebas que se comporta como el frontend: envía el token CSRF "double submit" en cada petición.
    private MockMvc mvc;

    // Cliente sin token CSRF, para comprobar que la API rechaza esas peticiones.
    @Autowired
    private MockMvc sinCsrf;

    @Autowired
    private org.springframework.web.context.WebApplicationContext contexto;

    // Corrección SonarQube java:S8745: una sola preparación por prueba (cliente con CSRF y usuarios base).
    @BeforeEach
    void preparar() {
        if (!usuarios.existsByEmail("gamer1@eventosgamer.cl")) {
            usuarios.save(new Usuario("gamer1@eventosgamer.cl", "Camila Rojas", encoder.encode("Gamer2026"), Rol.USER));
            usuarios.save(new Usuario("admin@eventosgamer.cl", "Admin", encoder.encode("Admin2026"), Rol.ADMIN));
            usuarios.save(new Usuario("gamer2@eventosgamer.cl", "Diego Muñoz", encoder.encode("Gamer2026"), Rol.USER));
        }
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity())
                .defaultRequest(get("/").cookie(new Cookie("XSRF-TOKEN", "token-csrf-de-prueba"))
                        .header("X-XSRF-TOKEN", "token-csrf-de-prueba"))
                .build();
    }

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder encoder;


    // ---------- Sumativa 2 ----------

    private static final String EVENTO_JSON = """
            {"nombre":"Torneo de prueba Rocket League","resumen":"Torneo 2v2 para probar la publicación",
             "descripcion":"Evento creado por las pruebas automatizadas para validar la publicación.",
             "categoria":"ESPORTS","juego":"Rocket League","modalidad":"ONLINE","fecha":"%s","hora":"18:00:00",
             "ciudad":"Santiago","enlaceTransmision":"https://twitch.tv/gamerzone"}
            """;

    private long publicarEvento(String token) throws Exception {
        String json = mvc.perform(post("/api/eventos").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EVENTO_JSON.formatted(LocalDate.now().plusDays(10))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comunidad.puedeAgregarMedios").value(true))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static byte[] pngDePrueba() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    @Test
    void publicarEventoEsPrivadoYValidaLosDatos() throws Exception {
        mvc.perform(post("/api/eventos").contentType(MediaType.APPLICATION_JSON)
                        .content(EVENTO_JSON.formatted(LocalDate.now().plusDays(10))))
                .andExpect(status().isUnauthorized());
        String t = token("gamer1@eventosgamer.cl", "Gamer2026");
        // Fecha pasada y enlace no https: rechazado con 400
        mvc.perform(post("/api/eventos").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                        .content(EVENTO_JSON.formatted(LocalDate.now().minusDays(1)).replace("https://twitch", "javascript:alert(1)//twitch")))
                .andExpect(status().isBadRequest());
        long id = publicarEvento(t);
        mvc.perform(get("/api/eventos/" + id).header("Authorization", "Bearer " + t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comunidad.publicadoPor").value("Camila Rojas"));
    }

    @Test
    void soloElAutorPuedeAgregarFotosYVideos() throws Exception {
        String autor = token("gamer1@eventosgamer.cl", "Gamer2026");
        String otro = token("gamer2@eventosgamer.cl", "Gamer2026");
        long id = publicarEvento(autor);
        String video = "{\"url\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\",\"titulo\":\"Tráiler del torneo\"}";
        // Otro usuario autenticado no puede modificar un evento ajeno (control de acceso por objeto)
        mvc.perform(post("/api/eventos/" + id + "/videos").header("Authorization", "Bearer " + otro)
                        .contentType(MediaType.APPLICATION_JSON).content(video))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/eventos/" + id + "/fotos").file(new MockMultipartFile("archivo", "f.png", "image/png", pngDePrueba()))
                        .param("descripcion", "Escenario").header("Authorization", "Bearer " + otro))
                .andExpect(status().isForbidden());
        // Solo enlaces https de YouTube
        mvc.perform(post("/api/eventos/" + id + "/videos").header("Authorization", "Bearer " + autor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://sitio-malicioso.example/watch?v=dQw4w9WgXcQ\",\"titulo\":\"Video\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/eventos/" + id + "/videos").header("Authorization", "Bearer " + autor)
                        .contentType(MediaType.APPLICATION_JSON).content(video))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.youtubeId").value("dQw4w9WgXcQ"));
    }

    @Test
    void enlacesDeVideoSoloDeYoutubeYConIdValido() throws Exception {
        String t = token("gamer1@eventosgamer.cl", "Gamer2026");
        long id = publicarEvento(t);
        String[] validos = {"https://youtu.be/jNQXAC9IVRw", "https://m.youtube.com/watch?feature=x&v=jNQXAC9IVRw",
                "https://www.youtube.com/shorts/jNQXAC9IVRw", "https://youtube.com/embed/jNQXAC9IVRw"};
        String[] invalidos = {"http://www.youtube.com/watch?v=jNQXAC9IVRw", "javascript:alert(1)",
                "https://www.youtube.com.evil.example/watch?v=jNQXAC9IVRw", "https://user@www.youtube.com/watch?v=jNQXAC9IVRw",
                "https://www.youtube.com/watch?v=corto", "https://www.youtube.com/watch?x=1", "https://youtu.be/<script>abc",
                "https://www.youtube.com/channel/jNQXAC9IVRw", "no es una url"};
        for (String url : invalidos) {
            mvc.perform(post("/api/eventos/" + id + "/videos").header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"" + url + "\",\"titulo\":\"Video\"}"))
                    .andExpect(status().isBadRequest());
        }
        for (String url : validos) {
            mvc.perform(post("/api/eventos/" + id + "/videos").header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"" + url + "\",\"titulo\":\"Video\"}"))
                    .andExpect(status().isCreated());
        }
        // Límite de videos por evento
        mvc.perform(post("/api/eventos/" + id + "/videos").header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"https://youtu.be/jNQXAC9IVRw\",\"titulo\":\"Video\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/eventos/" + id + "/videos").header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"https://youtu.be/jNQXAC9IVRw\",\"titulo\":\"Video\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reglasDePublicacionYAccesoDelAdmin() throws Exception {
        String t = token("gamer1@eventosgamer.cl", "Gamer2026");
        String fecha = LocalDate.now().plusDays(5).toString();
        // Juego fuera de la lista, presencial sin dirección y online sin enlace: 400
        for (String json : new String[] {
                EVENTO_JSON.formatted(fecha).replace("Rocket League\"", "Juego inventado\""),
                EVENTO_JSON.formatted(fecha).replace("\"ONLINE\"", "\"PRESENCIAL\""),
                EVENTO_JSON.formatted(fecha).replace("https://twitch.tv/gamerzone", "")}) {
            mvc.perform(post("/api/eventos").header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest());
        }
        long id = publicarEvento(t);
        // El ADMIN sí puede agregar medios a cualquier evento
        String admin = token("admin@eventosgamer.cl", "Admin2026");
        mvc.perform(get("/api/eventos/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.comunidad.puedeAgregarMedios").value(true));
        mvc.perform(get("/api/eventos/999999").header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/eventos/" + id + "/fotos/999999").header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void imagenesDemasiadoGrandesOVaciasSeRechazan() throws Exception {
        String t = token("gamer1@eventosgamer.cl", "Gamer2026");
        long id = publicarEvento(t);
        ByteArrayOutputStream grande = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4100, 10, BufferedImage.TYPE_INT_RGB), "png", grande);
        ByteArrayOutputStream jpg = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(30, 20, BufferedImage.TYPE_INT_RGB), "jpeg", jpg);
        byte[] pngConBasura = java.util.Arrays.copyOf(pngDePrueba(), 30);
        for (byte[] datos : new byte[][] {grande.toByteArray(), new byte[0], pngConBasura}) {
            mvc.perform(multipart("/api/eventos/" + id + "/fotos").file(new MockMultipartFile("archivo", "f.png", "image/png", datos))
                            .param("descripcion", "Prueba").header("Authorization", "Bearer " + t))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(multipart("/api/eventos/" + id + "/fotos").file(new MockMultipartFile("archivo", "f.png", "image/png", pngDePrueba()))
                        .param("descripcion", " ").header("Authorization", "Bearer " + t))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/eventos/" + id + "/fotos").file(new MockMultipartFile("archivo", "f.jpg", "image/jpeg", jpg.toByteArray()))
                        .param("descripcion", "Foto JPG").header("Authorization", "Bearer " + t))
                .andExpect(status().isCreated());
    }

    @Test
    void lasFotosSeValidanPorSuContenidoReal() throws Exception {
        String t = token("gamer1@eventosgamer.cl", "Gamer2026");
        long id = publicarEvento(t);
        // Un script disfrazado de imagen (extensión y Content-Type falsos) se rechaza
        mvc.perform(multipart("/api/eventos/" + id + "/fotos")
                        .file(new MockMultipartFile("archivo", "foto.png", "image/png", "<script>alert(1)</script>".getBytes()))
                        .param("descripcion", "Falsa").header("Authorization", "Bearer " + t))
                .andExpect(status().isBadRequest());
        String json = mvc.perform(multipart("/api/eventos/" + id + "/fotos")
                        .file(new MockMultipartFile("archivo", "escenario.png", "image/png", pngDePrueba()))
                        .param("descripcion", "Escenario principal").header("Authorization", "Bearer " + t))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long fotoId = ((Number) JsonPath.read(json, "$.id")).longValue();
        mvc.perform(get("/api/eventos/" + id + "/fotos/" + fotoId).header("Authorization", "Bearer " + t))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentType("image/png"));
        mvc.perform(get("/api/eventos/" + id + "/fotos/" + fotoId)).andExpect(status().isUnauthorized());
    }

    @Test
    void comentarValorarYCompartir() throws Exception {
        String t = token("gamer2@eventosgamer.cl", "Gamer2026");
        long id = publicarEvento(token("gamer1@eventosgamer.cl", "Gamer2026"));
        mvc.perform(post("/api/eventos/" + id + "/comentarios").header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"<b>¡Nos vemos ahí!</b>\"}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/eventos/" + id + "/valoracion").header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estrellas\":6}"))
                .andExpect(status().isBadRequest());
        for (int estrellas : new int[] {3, 5}) {
            mvc.perform(put("/api/eventos/" + id + "/valoracion").header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"estrellas\":" + estrellas + "}"))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(post("/api/eventos/" + id + "/compartir").header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"destino\":\"TELEGRAM\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/eventos/" + id + "/compartir").header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"destino\":\"SITIO\",\"mensaje\":\"¿Vamos?\"}"))
                .andExpect(status().isCreated());
        // Una sola valoración por usuario (la segunda actualiza la primera); el texto se guarda tal cual
        // y es el frontend (Thymeleaf th:text) el que lo escapa al mostrarlo.
        mvc.perform(get("/api/eventos/" + id).header("Authorization", "Bearer " + t))
                .andExpect(jsonPath("$.comunidad.totalValoraciones").value(1))
                .andExpect(jsonPath("$.comunidad.miValoracion").value(5))
                .andExpect(jsonPath("$.comunidad.comentarios[0].texto").value("<b>¡Nos vemos ahí!</b>"))
                .andExpect(jsonPath("$.comunidad.vecesCompartido").value(1))
                .andExpect(jsonPath("$.comunidad.puedeAgregarMedios").value(false));
        mvc.perform(get("/api/eventos/compartidos").header("Authorization", "Bearer " + t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mensaje").value("¿Vamos?"));
    }

    // Corrección SonarQube java:S4502: la protección CSRF está activa en todos los POST/PUT de la API.
    @Test
    void peticionesQueModificanSinTokenCsrfSonRechazadas() throws Exception {
        String t = token("gamer1@eventosgamer.cl", "Gamer2026");
        long id = publicarEvento(t);
        String comentario = "{\"texto\":\"Comentario forzado\"}";
        // Sin token CSRF
        sinCsrf.perform(post("/api/eventos/" + id + "/comentarios").header("Authorization", "Bearer " + t)
                        .contentType(MediaType.APPLICATION_JSON).content(comentario))
                .andExpect(status().isForbidden());
        // Cookie y header distintos (lo que podría intentar un sitio atacante)
        sinCsrf.perform(post("/api/eventos/" + id + "/comentarios").header("Authorization", "Bearer " + t)
                        .cookie(new Cookie("XSRF-TOKEN", "valor-1")).header("X-XSRF-TOKEN", "valor-2")
                        .contentType(MediaType.APPLICATION_JSON).content(comentario))
                .andExpect(status().isForbidden());
        sinCsrf.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"gamer1@eventosgamer.cl\",\"password\":\"Gamer2026\"}"))
                .andExpect(status().isForbidden());
    }

    private String token(String email, String password) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        // Corrección SonarQube java:S8786: se lee el JSON en vez de usar una expresión regular con retroceso.
        return JsonPath.read(json, "$.token");
    }

    @Test
    void endpointsPublicosNoRequierenToken() throws Exception {
        mvc.perform(get("/api/eventos/inicio")).andExpect(status().isOk());
        mvc.perform(get("/api/eventos/filtros")).andExpect(status().isOk());
        mvc.perform(get("/api/eventos").param("modalidad", "ONLINE")).andExpect(status().isOk());
    }

    @Test
    void endpointsPrivadosSinTokenResponden401() throws Exception {
        mvc.perform(get("/api/eventos/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/perfil")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/usuarios")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFalsificadoEsRechazado() throws Exception {
        String falso = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbkBldmVudG9zZ2FtZXIuY2wiLCJyb2xlcyI6WyJBRE1JTiJdfQ.firma-invalida";
        mvc.perform(get("/api/admin/usuarios").header("Authorization", "Bearer " + falso))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginValidoEntregaJwtYCredencialesInvalidasNo() throws Exception {
        assertThat(token("gamer1@eventosgamer.cl", "Gamer2026")).startsWith("eyJ");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"gamer1@eventosgamer.cl\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas"));
    }

    @Test
    void usuarioNoAdminRecibe403YAdminAccede() throws Exception {
        mvc.perform(get("/api/admin/usuarios").header("Authorization", "Bearer " + token("gamer1@eventosgamer.cl", "Gamer2026")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/usuarios").header("Authorization", "Bearer " + token("admin@eventosgamer.cl", "Admin2026")))
                .andExpect(status().isOk());
    }

    @Test
    void cincoIntentosFallidosBloqueanLaCuenta() throws Exception {
        usuarios.save(new Usuario("victima@eventosgamer.cl", "Victima", encoder.encode("Clave2026"), Rol.USER));
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"victima@eventosgamer.cl\",\"password\":\"mala" + i + "\"}"));
        }
        // Incluso con la contraseña correcta, la cuenta queda bloqueada temporalmente.
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"victima@eventosgamer.cl\",\"password\":\"Clave2026\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void registroValidaEntradasYNoPermiteDuplicados() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"email\":\"no-es-correo\",\"password\":\"corta\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Camila\",\"email\":\"gamer1@eventosgamer.cl\",\"password\":\"Clave2026\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void parametrosConInyeccionSqlNoAlteranLaConsulta() throws Exception {
        mvc.perform(get("/api/eventos").param("nombre", "' OR 1=1 --"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // Hallazgo de ZAP: parámetros demasiado largos o con cadenas de formato respondían 500.
    @Test
    void parametrosDemasiadoLargosRespondenBadRequestNoErrorInterno() throws Exception {
        mvc.perform(get("/api/eventos").param("ciudad", "Z".repeat(61)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos de entrada inválidos"));
        mvc.perform(get("/api/eventos").param("nombre", "ZAP%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void metodosHttpNoUsadosSonRechazados() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/api/eventos"))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/perfil"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void erroresNoExponenDetallesInternos() throws Exception {
        mvc.perform(get("/api/eventos").param("modalidad", "<script>"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos de entrada inválidos"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
