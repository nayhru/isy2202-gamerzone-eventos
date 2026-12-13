# Mapa de pruebas del frontend (eventos-gamer)

Proyecto: `eventos-gamer` (Spring Boot 4.1.2, Spring Security, Thymeleaf, Java 21).
Herramientas: JUnit 5, Mockito, AssertJ, spring-security-test (MockMvc), Bean Validation y JaCoCo 0.8.16.
Comando: `.\mvnw.cmd -B verify` (la regla de JaCoCo exige 90 % de instrucciones y de líneas a nivel BUNDLE).
Reporte: `eventos-gamer/target/site/jacoco/index.html`.

Todas las clases de prueba siguen el patrón AAA (comentarios `// Arrange`, `// Act`, `// Assert`) y usan
`@DisplayName` en español. Los casos de sesgo y ética llevan un comentario que explica el aspecto ético.

## Clase de producción → clase de prueba

| Clase de producción | Clase de prueba | Métodos y casos validados | Sesgo / ética |
|---|---|---|---|
| `EventosGamerApplication` | `EventosGamerApplicationTest` | Anotación `@SpringBootApplication`; `main()` levanta el contexto completo (Tomcat en puerto aleatorio, cliente HTTPS real con truststore) y se cierra al final | No |
| `backend.ApiDtos` (y sus records) | `backend.ApiDtosTest` | `Comentario.creadoLocal()` (UTC → hora de Santiago, y `null`); construcción y accesores de los DTO de autenticación, usuarios, moderación, eventos, comunidad, interacción y perfil | No |
| `backend.BackendClient` | `backend.BackendClientTest` (se mantuvo y se amplió) | TLS con truststore propio, rechazo de URL sin HTTPS, token CSRF nuevo por llamada, JWT en `Authorization`, todos los endpoints, traducción de errores HTTP a mensajes genéricos, API caída (503). Nuevos: `reportarComentario`, `crearUsuario`, `cambiarRol`, `cambiarEstado`, `comentariosParaModerar`, `moderar` | Sí: el rechazo de la API a que un admin se desactive a sí mismo llega con su motivo |
| `backend.BackendException` | `backend.BackendExceptionTest` | `getStatus()`, `getMessage()`, `noAutorizado()` para 401 y para otros códigos | No |
| `config.BackendAuthenticationProvider` | `config.BackendAuthenticationProviderTest` | Login exitoso (roles `ROLE_*`, `SesionBackend` en los detalles), 400/401 → `BadCredentialsException`, 429 → `LockedException`, otros → `AuthenticationServiceException`, `supports()` | Sí: mismo mensaje genérico para 400 y 401 (sin enumeración de usuarios); la contraseña no queda guardada en la sesión |
| `config.SecurityConfig` | `config.SecurityConfigTest` | `AuthenticationManager` usa el proveedor de la API; cabeceras CSP, HSTS, Referrer-Policy, Permissions-Policy, COEP/COOP/CORP y nosniff; firewall rechaza PUT y OPTIONS con 405 sin `Allow`; rutas privadas y `/admin/**` solo ADMIN; logout borra `JSESSIONID` | Sí: correo inexistente y contraseña incorrecta redirigen a la misma `/login?error` con el mismo texto; 429 → `/login?bloqueado` con aviso genérico |
| `config.SesionBackend` | `config.SesionBackendTest` | `actual()` con y sin autenticación, con detalles de otro tipo; `tokenActual()` y su excepción; serialización en la sesión | Sí (privacidad): el JWT vive en la sesión del servidor |
| `config.TomcatConfig` | `config.TomcatConfigTest` | `traceAlFirewall()`: el personalizador habilita TRACE en el conector para que lo rechace el firewall | No |
| `controller.AdminController` | `controller.AdminControllerTest` | `usuarios` (formulario nuevo o recibido por redirección), `crear` (válido, rol inválido, datos inválidos, 409, otro error, 401), `cambiarRol` (válido, rol manipulado, 401, usuario sin ADMIN → 403), `cambiarEstado` (activar, desactivar, rechazo de la API), `comentarios` (con y sin pendientes), `moderar` (motivo recortado a 200, sin motivo, estado inválido, error de la API) | Sí: el admin no ve "Desactivar" ni "Quitar admin" en su propia fila y sí en las demás; roles distintos de USER/ADMIN nunca llegan a la API; solo estados PUBLICADO/OCULTO; textos reportados con `<script>` se muestran escapados al moderador |
| `controller.AuthController` | `controller.AuthControllerTest` | `login` (página y avisos), `registro`, `registrar` (válido, contraseñas distintas, sin contraseña, 409, otro error) | Sí: nombres diversos llegan a la API tal cual; `/login?error` no revela si el correo existe; las contraseñas no se devuelven al formulario |
| `controller.ComunidadController` | `controller.ComunidadControllerTest` | `publicar` (presencial válido con limpieza de textos, sin dirección, online sin enlace, juego fuera de lista, sin juego, 401), `agregarFoto` (vacía, mayor a 2 MB, descripción recortada, archivo ilegible), `foto` (sin tipo → 404, imagen con `no-store`), `agregarVideo` (recorte), `comentar` (limpio, nulo, más de 500, token expirado), `reportar`, `valorar` fuera de rango, `compartir` (Facebook y sitio) | Sí: reportar usa el token del usuario; el rechazo de la API (reporte propio o repetido) se informa; reportar exige sesión y CSRF |
| `controller.EventoController` | `controller.EventoControllerTest` | `buscar` (filtros válidos, nombre recortado a 60, juego/ciudad fuera de la lista descartados), `detalle` (exige sesión, usa el token, solo redes de la lista) | Sí: comentarios con `<script>` escapados; "Reportar" aparece en comentarios ajenos y no en el propio (`propio=true`); el JWT nunca aparece en el HTML |
| `controller.GlobalModelAdvice` | `controller.GlobalModelAdviceTest` | `avatarActual` (sin sesión, avatar elegido, sin avatar, avatar desconocido), `archivoMuyGrande` (413), `errorBackend` (401 cierra la sesión; 403/404/500/503 se mantienen; 200/302/600 → 502) | Sí (privacidad): la página de error es genérica y no muestra el detalle interno |
| `controller.HomeController` | `controller.HomeControllerTest` | `home` sin sesión, con sesión y con autenticación sin datos de la API; `recetas` redirige a `/home` | Sí (privacidad): lo compartido solo se pide con sesión y el token no se imprime |
| `controller.PerfilController` | `controller.PerfilControllerTest` | `ver` (con perfil, sin perfil, sin sesión), `guardar` (válido, sin avatar, avatar o juegos fuera de lista, gamertag inválido, 409, otro error, 401) | Sí (privacidad): el token no aparece en la página del perfil |
| `model.Catalogos` | `model.CatalogosTest` | Orden y emojis de `AVATARES`; `JUEGOS_EVENTO` = `JUEGOS` + "Varios"; listas inmutables | No |
| `model.Categoria` | `model.CategoriaTest` | `getEtiqueta()` de las 5 categorías; `valueOf` rechaza valores inventados | No |
| `model.Destino` | `model.DestinoTest` | `enlace()` para SITIO (null), X, Facebook y WhatsApp con codificación URL; `esRedSocial()`; `getEtiqueta()` | Sí: un texto malicioso queda codificado y no puede cambiar el destino (sin open redirect) |
| `model.EventoForm` | `model.EventoFormTest` | Getters/setters; formulario vacío; fecha pasada; enlace no https o con caracteres peligrosos; ciudad con símbolos | Sí: acepta ciudades con ñ, tildes y apóstrofos (Ñuñoa, Concón, Río Ibáñez, O'Higgins y O’Higgins con apóstrofo tipográfico) |
| `model.Modalidad` | `model.ModalidadTest` | `getEtiqueta()`; lista cerrada | No |
| `model.NuevoUsuarioForm` | `model.NuevoUsuarioFormTest` | Rol por defecto USER; getters/setters; correo y contraseña inválidos | Sí: acepta nombres diversos igual que el registro público; rechaza solo nombres inválidos; reglas de contraseña idénticas para USER y ADMIN |
| `model.Perfil` | `model.PerfilTest` | Valores por defecto; getters/setters; `setJuegos(null)` deja lista vacía; gamertag inválido; más de 10 juegos; avatar vacío | No |
| `model.RegistroForm` | `model.RegistroFormTest` | Registro válido; nombre largo; contraseñas débiles; correos inválidos; confirmación obligatoria | Sí: acepta María José O'Ryan, José Ñancupil, Ana Pérez-Cotapos, Pía Ñuñoa, Zoë Saldaña, Nguyễn Văn An, Ayelén Quispe Mamani, D'Arcy St. John, Li, Bernardo O’Higgins; rechaza solo vacíos, una letra, números, HTML o inyección SQL |
| `model.Servicio` | `model.ServicioTest` | `getEtiqueta()` y `getIcono()` de los 4 servicios | No |

Además se mantiene `EventosGamerApplicationTests` (21 pruebas de integración MockMvc de la capa de seguridad:
hallazgos de ZAP, CSRF, login, XSS en comentarios, fotos y flujos de comunidad).

## Totales

| Indicador | Valor |
|---|---|
| Clases de producción | 24 (sin contar los records internos de `ApiDtos`) |
| Clases de prueba | 25 (una `<Clase>Test` por clase de producción, más `EventosGamerApplicationTests`) |
| Métodos de prueba declarados (`@Test` y `@ParameterizedTest`) | 201 |
| Ejecuciones de prueba (contando cada caso parametrizado) | 281, todas exitosas |
| Cobertura de instrucciones | 99,68 % (3694 de 3706) |
| Cobertura de líneas | 99,53 % (634 de 637) |
| Cobertura de ramas | 98,97 % (193 de 195) |
| Cobertura de métodos | 99,22 % (253 de 255) |
| Regla JaCoCo (instrucciones y líneas ≥ 90 %) | Cumplida: "All coverage checks have been met", BUILD SUCCESS |

## Lo que queda sin cubrir

- `BackendClient.ArchivoSubido.equals()` y `hashCode()`: se sobrescriben solo por convención y el cliente HTTP nunca los llama (2 líneas).
- `BackendClient.perfil()`: la rama que responde un error distinto de 404 dentro de `exchange` (1 línea, 1 rama); las pruebas existentes de `BackendClientTest` no la alcanzan.
- `ComunidadController.publicar()`: una combinación de la condición del juego (juego nulo frente a juego en blanco), 1 rama.
