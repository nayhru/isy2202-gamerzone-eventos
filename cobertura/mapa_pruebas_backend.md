# Mapa de pruebas del backend (eventos-gamer-api)

Proyecto: `eventos-gamer-api` (Spring Boot 4.1.2, Java 21). Herramientas: JUnit 5 (Jupiter), Mockito, AssertJ,
`@DataJpaTest` con H2, MockMvc y JaCoCo 0.8.16.

Cada clase de producción tiene su clase de prueba `<Clase>Test` en el mismo paquete bajo `src/test/java`.
Todas las pruebas siguen el patrón AAA (`// Arrange`, `// Act`, `// Assert`) y tienen `@DisplayName` en español.
Las clases anidadas (records y enums dentro de otra clase) se prueban en la clase de prueba de su clase externa.

Ejecución: `.\mvnw.cmd -B verify` → **BUILD SUCCESS**, 276 ejecuciones de prueba, 0 fallos, regla JaCoCo (≥ 90 %) cumplida.

## Resumen

| Indicador | Valor |
|---|---|
| Clases de producción (de primer nivel) | 43 |
| Clases de prueba unitarias / de componente (`*Test`) | 43 (una por clase) |
| Clase de pruebas de integración existente (`EventosGamerApiApplicationTests`) | 1 (19 pruebas, se mantiene) |
| Total de clases de prueba | 44 |
| Métodos de prueba (`@Test` + `@ParameterizedTest`) | 190 (171 nuevos + 19 de integración) |
| Ejecuciones de prueba (contando cada caso parametrizado) | 276 |
| Cobertura de instrucciones | **99,42 %** (4473 / 4499) |
| Cobertura de líneas | **99,50 %** (790 / 794) |
| Cobertura de ramas | **96,06 %** (244 / 254) |
| Cobertura de métodos | **100 %** (300 / 300) |

## Tabla: clase de producción → clase de prueba

Columna "Sesgo / ética": indica si la clase de prueba incluye casos explícitos de sesgo, trato igualitario,
privacidad o gobernanza (agrupados con `@Nested` y con un comentario que explica el aspecto ético).

| Clase de producción | Clase de prueba | Métodos / casos validados | Sesgo / ética | Cob. instr. |
|---|---|---|---|---|
| `EventosGamerApiApplication` | `EventosGamerApiApplicationTest` | `main` arranca Spring Boot con la clase y los argumentos (SpringApplication simulado con `mockStatic`) | No | 100 % |
| `controller.AdminController` | `AdminControllerTest` | `usuarios`, `crear`, `cambiarRol`, `cambiarEstado`, `comentarios`, `moderar`; el admin se toma del token (`Principal`) | No | 100 % |
| `controller.AuthController` | `AuthControllerTest` | `login` (éxito y error genérico), `registro` con nombre diverso | Sí (nombre "María José O'Ryan") | 100 % |
| `controller.EventoController` | `EventoControllerTest` | `inicio`, `filtros`, `buscar`, `detalle`, `publicar`, `agregarFoto`, `foto` (tipo real, `inline`, `no-store`), `agregarVideo`, `comentar`, `reportar`, `valorar`, `compartir`, `compartidos` | No | 100 % |
| `controller.ManejadorErrores` | `ManejadorErroresTest` | `estado` (con y sin motivo), `entradaInvalida` (400), `archivoInvalido` (413 y 400), `noEncontrado` (404), `inesperado` (500 sin clase, traza ni SQL) | Sí (privacidad: no expone detalles internos) | 100 % |
| `controller.PerfilController` | `PerfilControllerTest` | `obtener` (200 y 404), `guardar`, `juegosDisponibles` | No | 100 % |
| `dto.Dtos` (y sus 26 records) | `DtosTest` | `EventoResumen.de`, `EventoDetalle.de` (listas, servicios y agenda), accesores de DTO de administración y perfil, validaciones con `jakarta.validation.Validator` (estrellas 1–5, enlace solo https, gamertag, correo, `ModerarRequest`) | Sí: nombres diversos (12 nombres reales aceptados, 6 entradas inválidas rechazadas), política de contraseña; privacidad: ningún DTO de salida tiene campos de contraseña o hash | 100 % |
| `model.Categoria` | `CategoriaTest` | `values`, `valueOf` (y rechazo de valores desconocidos) | No | 100 % |
| `model.Comentario` (y `Estado`) | `ComentarioTest` | Constructor, `sumarReporte`, `moderar` (oculta sin borrar el texto), estados posibles | Sí (moderación sin borrado) | 100 % |
| `model.Compartido` (y `Destino`) | `CompartidoTest` | Constructor y getters, lista cerrada de destinos | No | 100 % |
| `model.Evento` (y `DatosEvento`) | `EventoTest` | Constructor desde `DatosEvento` (afiche derivado de la categoría), valores iniciales y listas vacías | No | 100 % |
| `model.EventoFoto` | `EventoFotoTest` | Constructor, getters, tamaño máximo 2 MB, copia defensiva del contenido | No | 100 % |
| `model.EventoVideo` | `EventoVideoTest` | Guarda solo el id de 11 caracteres y el título | No | 100 % |
| `model.ItemAgenda` | `ItemAgendaTest` | Getters con datos cargados como lo haría JPA | No | 100 % |
| `model.Modalidad` | `ModalidadTest` | `values`, `valueOf` estricto | No | 100 % |
| `model.Perfil` | `PerfilTest` | Constructor, setters de preferencias, `setJuegos`/`getJuegos` (ida y vuelta, nulo y vacío) | No | 100 % |
| `model.ReporteComentario` (y `Clave`) | `ReporteComentarioTest` | Clave compuesta; misma persona + mismo comentario = misma clave | Sí (una persona no puede ocultar un comentario sola) | 100 % |
| `model.Rol` | `RolTest` | `values`, `valueOf` no permite inventar roles | No | 100 % |
| `model.Servicio` | `ServicioTest` | `values`, `valueOf` en un `EnumSet` | No | 100 % |
| `model.Usuario` | `UsuarioTest` | Constructor (cuenta activa por defecto), `setRol`, `setActivo` | No | 100 % |
| `model.Valoracion` (y `Clave`) | `ValoracionTest` | `setEstrellas`, igualdad de la clave evento + usuario | No | 100 % |
| `repository.ComentarioRepository` | `ComentarioRepositoryTest` (`@DataJpaTest`) | `listar` (solo publicados del evento, más nuevo primero), `paraModerar` (ocultos primero, luego los más reportados) | No | interfaz |
| `repository.CompartidoRepository` | `CompartidoRepositoryTest` (`@DataJpaTest`) | `countByEventoId`, `recientesEnElSitio` (solo destino SITIO) | No | interfaz |
| `repository.EventoRepository` | `EventoRepositoryTest` (`@DataJpaTest`) | `buscar` con filtros y sin distinguir mayúsculas, intento de inyección SQL tratado como texto, `ciudades`, `juegos`, `findTop4...` | No | interfaz |
| `repository.FotoRepository` | `FotoRepositoryTest` (`@DataJpaTest`) | `listar` (proyección liviana), `countByEventoId`, `findByIdAndEventoId` (no entrega fotos de otro evento) | No | interfaz |
| `repository.PerfilRepository` | `PerfilRepositoryTest` (`@DataJpaTest`) | `existsByGamertagIgnoreCaseAndUsuarioIdNot` | No | interfaz |
| `repository.ReporteComentarioRepository` | `ReporteComentarioRepositoryTest` (`@DataJpaTest`) | `existsById` con clave compuesta (reporte repetido) | Sí (un reporte por persona) | interfaz |
| `repository.UsuarioRepository` | `UsuarioRepositoryTest` (`@DataJpaTest`) | `findByEmail`, `existsByEmail`, `findAllByOrderByEmailAsc`, `countByRolAndActivoTrue` | Sí (nombres "María José O'Ryan" y "Nguyễn Văn An" se guardan y recuperan intactos) | interfaz |
| `repository.ValoracionRepository` | `ValoracionRepositoryTest` (`@DataJpaTest`) | `promedio`, `total` (con y sin valoraciones) | No | interfaz |
| `repository.VideoRepository` | `VideoRepositoryTest` (`@DataJpaTest`) | `findByEventoIdOrderByIdAsc`, `countByEventoId` | No | interfaz |
| `security.JwtAuthFilter` | `JwtAuthFilterTest` | Token válido con roles, token sin roles, sin cabecera, esquema Basic y token inválido | No | 100 % |
| `security.JwtService` | `JwtServiceTest` | `generar`/`validar`, `expiracionEnSegundos`, secreto corto, token expirado, alterado, otra clave, otro emisor, vacío y nulo | No | 100 % |
| `security.LoginAttemptService` | `LoginAttemptServiceTest` | Bloqueo al 5.º intento, reinicio con login exitoso, ventana de bloqueo vencida | Sí: el bloqueo aplica igual a cuentas de admin y de usuario; el bloqueo de una cuenta no afecta a otras | 100 % |
| `security.SecurityConfig` | `SecurityConfigTest` (`@SpringBootTest` + MockMvc) | `passwordEncoder` (BCrypt con sal), 401 en JSON con cabeceras de seguridad, 403 sin rol ADMIN, firewall 405 | No | 100 % |
| `security.TomcatConfig` | `TomcatConfigTest` | `traceAlFirewall` habilita TRACE en el conector para que lo rechace el firewall | No | 100 % |
| `service.AdminService` | `AdminServiceTest` | `crearUsuario` (normaliza correo, guarda hash, 409), `cambiarRol`, `cambiarEstado`, `comentarios`, `moderar` (motivo por defecto, republicar, 404) | Sí: un admin no puede cambiar su propio rol ni desactivarse; no se puede quitar el último admin activo; nada se borra; el log no contiene la contraseña ni el hash | 100 % |
| `service.AuthService` | `AuthServiceTest` | `login` (éxito, roles), `registrar` (normaliza, siempre USER, 409), `listar`, `normalizar`, `roles` | Sí: mismo error genérico para correo inexistente, contraseña incorrecta y cuenta desactivada (sin enumeración de usuarios); bloqueo igual para admin y usuario; el correo en mayúsculas no esquiva el bloqueo; los logs no contienen contraseña, token ni hash | 100 % |
| `service.ComunidadService` | `ComunidadServiceTest` | `publicar` (validaciones), `detalle` (promedio, mi valoración, comentarios propios, "GamerZone"), `agregarFoto`, `foto`, `agregarVideo` (403 a otros usuarios), `comentar`, `reportar`, `valorar`, `compartir`, `compartidosRecientes` | Sí: la moderación se aplica igual a ADMIN y USER (comentar y compartir); un comentario de un ADMIN también se puede reportar; nadie reporta su propio comentario ni dos veces; con 3 reportes se oculta sin borrar | 100 % |
| `service.EnlaceYoutube` | `EnlaceYoutubeTest` | `extraerId` (8 formatos válidos, 14 enlaces rechazados: http, `javascript:`, dominios ajenos, usuario en la URL, ids inválidos), `idValido` | No | 98,5 % |
| `service.EventoService` | `EventoServiceTest` | `inicio` (solo destacados), `buscar` (vacíos a nulo, recorte), `filtros` | No | 100 % |
| `service.ImagenSegura` (y `Resultado`) | `ImagenSeguraTest` | PNG y JPEG válidos, datos pegados al final se eliminan, copia defensiva, vacío (400), > 2 MB (413), firma desconocida, contenido corrupto, dimensiones excesivas | No | 90,8 % |
| `service.ModeracionService` (y `Categoria`, `Resultado`) | `ModeracionServiceTest` | `revisar`, `categoria`, `palabras`, `sinRepetidas`, `Resultado.mensaje`, descripciones de categoría; 55 casos parametrizados | Sí (ver detalle abajo) | 100 % |
| `service.PerfilService` | `PerfilServiceTest` | `obtener`, `guardar` (nuevo y existente), lista blanca de avatares y juegos, gamertag ocupado (409), cuenta desactivada o inexistente (401) | No | 100 % |

Las interfaces de repositorio no generan bytecode propio que JaCoCo mida (Spring Data crea la implementación),
por eso aparecen como "interfaz"; sus consultas se validan contra H2 con `@DataJpaTest`.

## Detalle de las pruebas de sesgo y ética de `ModeracionServiceTest`

| Grupo (`@Nested`) | Qué valida | Ejemplos |
|---|---|---|
| Sesgo: no bloquea palabras legítimas (falsos positivos) | Se compara por palabra completa, no por subcadena | "computadora", "disputa", "reputación", "Puerto Montt", "Culiacán", "Sudáfrica", "Voy a matar al jefe final", "Ganamos 3 a 1 en la copa 2026" |
| Sesgo cultural: respeta el habla coloquial chilena | Coloquialismos que no son insultos por sí mismos no se castigan | "weón", "WEÓN", "huevón", "weoooón", "weona", "cachai" |
| Equidad: detecta la misma palabra escrita de distintas formas | El filtro no depende de cómo escribe cada persona | "PUTA", "PUUUUTA", "p.u.t.4", "p u t a", "put@", "1mb3cil", "IMBÉCIL", "m13rd4", "m@ric0n", "$udaca" |
| Frases: amenazas y contenido ilegal | Categorías AMENAZA y CONTENIDO_ILEGAL | "te voy a matar", "Los voy a matar a todos", "vendo cocaína", "cuentas robadas", "tarjetas clonadas", "VENDO CHEATS" |
| Ética: mensaje al usuario | El mensaje indica la categoría y no repite el texto ofensivo | "...infringe las normas de la comunidad (lenguaje ofensivo)" |
| Casos límite | Nulo, vacío o en blanco se permite; normalización de tildes, l33t y letras sueltas | `null`, "", "   ", "¡HÓLA, p.u.t.4 G4M3R!" → [hola, puta, gamer] |

## Clases con menor cobertura (instrucciones)

| Clase | Instrucciones | Ramas | Motivo de lo no cubierto |
|---|---|---|---|
| `service.ImagenSegura` | 90,8 % | 36/42 | Ramas defensivas difíciles de provocar: `ImageIO` sin lector disponible o flujo nulo, JPEG con canal alfa al recodificar y `ImageIO.write` que devuelve `false` |
| `service.EnlaceYoutube` | 98,5 % | 52/54 | Dos ramas defensivas (ruta nula de `URI.getPath()` y una combinación de la validación del esquema) que no se dan con URL https reales |
| `service.AdminService` | 100 % | 21/22 | Una combinación de la condición de rol: asignar ADMIN a una cuenta que ya es ADMIN |
| `service.AuthService` | 100 % | 15/16 | Combinación de la condición del login exitoso con usuario ausente (imposible: si no hay usuario, la clave nunca coincide) |
| Resto de las clases | 100 % | — | — |

## Sesgos y defectos que encontraron las pruebas (corregidos)

Las pruebas de sesgo no solo confirmaron el comportamiento esperado: encontraron tres problemas reales en el código
de producción. Cada uno se corrigió y quedó una prueba de regresión que falla si el problema vuelve.

1. **Falso positivo en el filtro de moderación: "retrasado".** La palabra estaba en la lista de discurso de odio, pero
   en un sitio de eventos es de uso legítimo ("el torneo fue retrasado una hora"). Se retiró de la lista de palabras
   sueltas. Regresión: `ModeracionServiceTest` > FalsosPositivos ("El torneo fue retrasado una hora por la lluvia").
2. **Apóstrofo tipográfico en nombres y ciudades.** Se aceptaba `O'Ryan` con apóstrofo recto, pero no `O’Higgins` con
   el apóstrofo tipográfico (U+2019) que insertan los teclados de iOS y macOS. Se agregó `’` a los patrones de nombre y
   ciudad en la API (`Dtos`) y en el frontend (`RegistroForm`, `NuevoUsuarioForm`, `EventoForm`). Regresión:
   `DtosTest`, `RegistroFormTest` y `EventoFormTest` ("Bernardo O’Higgins", "María José O’Ryan", "O’Higgins").
3. **Orden de la bandeja de moderación.** `paraModerar` ordenaba `estado DESC` sobre un texto, y como
   `'PUBLICADO' > 'OCULTO'` los comentarios ocultos quedaban al final. Se cambió por un `CASE` explícito: primero los
   ocultos, luego los más reportados. Regresión: `ComentarioRepositoryTest`.

## Observación pendiente (no es un problema de seguridad)

- **Regla del último administrador con admins inactivos.** Al degradar a un ADMIN que ya está desactivado, el servicio
  igual exige que haya más de un admin activo, aunque esa acción no reduce la cantidad de admins activos. Es una
  restricción más estricta de lo necesario y se deja así por prudencia.
