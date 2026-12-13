# GamerZone Eventos

Aplicación web segura para reunir los eventos de la comunidad gamer en Chile.
Actividad formativa de la semana 1 de *Seguridad y calidad en el desarrollo de software* (ISY2202).

## Tecnologías

- Java 21
- Maven (incluye Maven Wrapper: `mvnw` / `mvnw.cmd`)
- Spring Boot 4.1.2 (Spring Web MVC)
- Spring Security
- Thymeleaf + `thymeleaf-extras-springsecurity6`
- Jakarta Bean Validation

## Cómo ejecutar

Requisito: JDK 21 o superior (`JAVA_HOME` apuntando a él).

```bash
# Linux / macOS / WSL
./mvnw spring-boot:run

# Windows (PowerShell o CMD)
mvnw.cmd spring-boot:run
```

Luego abrir <http://localhost:8080/home>.

Para ejecutar las pruebas automatizadas de seguridad:

```bash
./mvnw test
```

## Usuarios de prueba

| Correo | Contraseña | Roles |
|---|---|---|
| admin@eventosgamer.cl | Admin2026 | ADMIN, USER |
| gamer1@eventosgamer.cl | Gamer2026 | USER |
| gamer2@eventosgamer.cl | Gamer2026 | USER |

También se puede crear una cuenta nueva desde `/registro`; queda habilitada de inmediato para iniciar sesión.

## Funcionalidades y acceso

| Ruta | Acceso | Descripción |
|---|---|---|
| `/`, `/home` | Pública | Próximos eventos, eventos destacados y publicidad de marcas asociadas |
| `/registro` | Pública | Registro con nombre, correo y contraseña |
| `/login` | Pública | Inicio de sesión |
| `/eventos` | Privada | Listado con búsqueda por categoría, fecha y ubicación |
| `/eventos/{id}` | Privada | Detalle: descripción, dirección, fecha y hora, organizadores, servicios y expositores |
| `/perfil` | Privada | Perfil con gamertag, avatar, juegos de interés y opciones de notificación |
| `/admin/usuarios` | Solo rol ADMIN | Lista de usuarios registrados y sus roles |

## Arquitectura

Arquitectura en tres capas:

1. **Presentación:** vistas Thymeleaf (`src/main/resources/templates`) y CSS (`src/main/resources/static/css`).
2. **Lógica (backend):** controladores (`controller`) que atienden las rutas y servicios (`service`) con las reglas de negocio.
3. **Datos:** en esta primera iteración los datos viven en memoria. Los usuarios se guardan en un
   `InMemoryUserDetailsManager` con contraseñas cifradas con BCrypt; los eventos y perfiles en colecciones
   de los servicios. Se reemplazará por una base de datos en las siguientes semanas.

Spring Security actúa como filtro entre el navegador y los controladores: toda petición pasa por la
cadena de filtros, que decide si la ruta es pública, si requiere sesión o si requiere un rol específico.

```
src/main/java/cl/duoc/eventosgamer
├── config/SecurityConfig.java      Reglas de acceso, login, logout, headers y usuarios en memoria
├── controller/                      Home, Auth (login/registro), Evento, Perfil, Admin
├── model/                           Evento, Categoria, Servicio, Usuario, Perfil, RegistroForm
└── service/                         EventoService, UsuarioService, PerfilService
```

## Medidas de seguridad aplicadas

- **Autenticación** con formulario propio (`/login`) gestionado por Spring Security.
- **Autorización:** rutas públicas explícitas; todo lo demás exige sesión, y `/admin/**` exige rol ADMIN.
- **Contraseñas con hash BCrypt**, nunca en texto plano (usuarios de prueba y usuarios registrados).
- **Protección CSRF** activa: todos los formularios POST incluyen el token (Thymeleaf lo agrega automáticamente).
- **Validación de entradas** en el servidor (Bean Validation): formato de correo, largo y complejidad de
  contraseña, confirmación de contraseña, correo duplicado y gamertag con patrón permitido.
- **Listas blancas** para avatar y juegos del perfil: solo se aceptan valores conocidos.
- **El perfil se obtiene del usuario autenticado**, no de un parámetro de la URL, por lo que un usuario no
  puede ver ni modificar el perfil de otro.
- **Salida escapada** por Thymeleaf (`th:text`), lo que previene XSS.
- **Headers de seguridad:** Content-Security-Policy restrictiva (`default-src 'self'`, sin scripts ni estilos
  inline, `frame-ancestors 'none'`), `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` y
  `Cache-Control: no-store` en respuestas autenticadas.
- **Manejo seguro de errores:** página de error propia sin trazas ni mensajes internos
  (`server.error.include-stacktrace=never`).
- **Cookie de sesión** `HttpOnly` y `SameSite=Lax`, con expiración a los 30 minutos de inactividad.
- **Protección contra fijación de sesión** (comportamiento por defecto de Spring Security).

## Pruebas automatizadas

`src/test/java/.../EventosGamerApplicationTests.java` verifica:

- Las páginas públicas responden sin sesión.
- Las privadas redirigen al login.
- Los 3 usuarios de prueba pueden autenticarse y una contraseña incorrecta es rechazada.
- Un usuario sin rol ADMIN recibe 403 en `/admin/usuarios` y el admin sí accede.
- El registro crea un usuario que puede iniciar sesión, los datos inválidos se rechazan y un POST sin token CSRF es bloqueado.
