# GamerZone Eventos: seguridad y calidad en aplicaciones web (ISY2202, Semanas 3 a 9)

Sitio web de eventos para la comunidad gamer en Chile, construido en tres capas aisladas en contenedores
verificado contra el OWASP Top 10 (2021) con OWASP ZAP, analizado con SonarQube y
OWASP Dependency-Check, y cubierto con pruebas unitarias sobre el 99 % (JaCoCo).

| Carpeta | Contenido |
|---|---|
| `eventos-gamer/` | **Frontend**: Spring Boot 4 + Spring Security + Thymeleaf (HTTPS, puerto 8443) |
| `eventos-gamer-api/` | **Backend**: API REST con Spring Boot 4 + Spring Security + JWT + Spring Data JPA (HTTPS, puerto 8444) |
| `eventos-gamer-api/db/` | **Base de datos**: scripts de creación (`01_schema.sql`), datos (`02_datos.sql`), usuario de mínimos privilegios (`03_usuario_app.sh`) y cambios de las Sumativas 2 y 3 y de la EFT (`04_sumativa2.sql`, `05_sumativa3.sql`, `06_eft.sql`) para MySQL 8.4 |
| `certs/` | Script `generar_certificados.sh`, que crea el certificado TLS autofirmado (keystore y truststore PKCS12) con las claves de `.env`. Los certificados no se versionan |
| `cobertura/` | **Sumativa 3**: reportes JaCoCo inicial (`01_inicial`) y final (`02_final`), reporte Surefire, informe PDF de pruebas y mapas clase → clase de prueba. **EFT**: reportes finales en `03_eft` |
| `zap/` | Reportes de OWASP ZAP (Sumativas 1 y 3, antes y después) y definiciones OpenAPI usadas para escanear la API. **EFT**: `zap/eft` (escaneos 08 a 10 antes de corregir y 11 a 13 finales, con sus scripts) |
| `sonar/` | **Sumativa 2**: instalación de SonarQube (`docker-compose.sonar.yml`) y evidencia de los análisis `01_antes`, `02_despues_funcionalidades`, `03_final` y `04_eft` |
| `dependency-check/` | **Sumativa 2**: reportes de OWASP Dependency-Check (dependencias con CVE conocidas) antes y después de la corrección. **EFT**: `03_eft_*` (primera ejecución) y `04_eft_final_*` (falsos positivos justificados en `dependency-check-suppression.xml`) |
| `evidencias_s5/` | **Sumativa 2**: capturas de las funcionalidades nuevas y evidencia de seguridad de la API y la base de datos |
| `e2e/` | Prueba de punta a punta contra los contenedores (`pruebas_e2e.sh`) y demostración del ciclo de vida del JWT (`demo_jwt.sh`) |
| `docker-compose.yml` | Orquestación de los tres contenedores |

## Arquitectura

```
Navegador ──HTTPS:8443──▶ Frontend (Thymeleaf + Spring Security, sesión con token JWT guardado en el servidor)
                               │
                               └──HTTPS:8444 (Authorization: Bearer JWT)──▶ Backend API REST (Spring Security stateless + JWT)
                                                                                   │
                                                                                   └──TLS (sslMode=REQUIRED)──▶ MySQL 8.4 (red interna de Docker)
```

## Ejecución con Docker

Requisitos: Docker Desktop y JDK 21.

```bash
cp .env.example .env            # completar las contraseñas y el secreto JWT (mínimo 32 caracteres)
bash certs/generar_certificados.sh   # crea el certificado TLS con las claves de .env (keytool del JDK)
cd eventos-gamer-api && ./mvnw package -DskipTests && cd ..
cd eventos-gamer     && ./mvnw package -DskipTests && cd ..
docker compose up -d --build
```

Abrir <https://localhost:8443/home>. El certificado es autofirmado, así que el navegador pedirá aceptarlo una vez.

Al recompilar, actualiza la fecha de los JAR antes de reconstruir las imágenes. Spring Boot fija la fecha de los JAR
en 1980 (builds reproducibles) y Docker Desktop puede no detectar el JAR nuevo si el tamaño no cambia:

```bash
touch eventos-gamer/target/*.jar eventos-gamer-api/target/*.jar && docker compose up -d --build
```

## Usuarios de prueba

| Correo | Contraseña | Rol |
|---|---|---|
| admin@eventosgamer.cl | Admin2026 | ADMIN |
| gamer1@eventosgamer.cl | Gamer2026 | USER |
| gamer2@eventosgamer.cl | Gamer2026 | USER |
| empresa1@eventosgamer.cl | Empresa2026 | EMPRESA |
| empresa2@eventosgamer.cl | Empresa2026 | EMPRESA |

## Rutas del frontend

| Ruta | Acceso | Funcionalidad |
|---|---|---|
| `/`, `/home` | Pública | Eventos más recientes y populares, banners comerciales y acceso al login |
| `/eventos` | Pública | Búsqueda por nombre, categoría, juego, ubicación, fecha y modalidad (presencial/online) |
| `/eventos/{id}` | Privada | Detalle: agenda y cronograma, lugar o enlace de transmisión, requisitos, afiche, organizadores, expositores y servicios |
| `/registro`, `/login` | Pública | Registro e inicio de sesión (validado contra la API) |
| `/perfil` | Privada | Perfil gamer guardado en la base de datos |
| `/eventos/nuevo` | Privada | **Publicar un evento** (Sumativa 2) |
| `/eventos/{id}/fotos`, `/videos` | Privada (autor o ADMIN) | **Agregar fotos** (JPG/PNG, 2 MB) **y videos de YouTube** al evento |
| `/eventos/{id}/comentarios`, `/valoracion` | Privada | **Comentar y valorar** (1 a 5 estrellas) |
| `/eventos/{id}/compartir` | Privada | **Compartir** en el sitio o en X, Facebook y WhatsApp |
| `/recetas` | Pública | Ruta de compatibilidad con el enunciado: redirige al inicio |
| `/eventos/{id}/comentarios/{comentarioId}/reporte` | Privada | **Reportar un comentario** ajeno (Sumativa 3); con 3 reportes se oculta |
| `/admin/usuarios` | Solo ADMIN | **Gestionar usuarios** (Sumativa 3): crear USER o ADMIN, cambiar rol, activar o desactivar (nada se borra) |
| `/admin/comentarios` | Solo ADMIN | **Moderar comentarios** (Sumativa 3): ocultos y reportados primero; publicar u ocultar con motivo |
| `/registro/empresa` | Pública | **Portal de empresas** (EFT): registro de una cuenta de empresa (rol EMPRESA) |
| `/empresa/marcas`, `/empresa/marcas/nueva`, `/empresa/marcas/{id}` | Solo EMPRESA | **Gestión de marcas** (EFT): secciones de publicidad (inicio, búsqueda, detalle de evento) y eventos donde la marca estará presente. Cada empresa ve y edita solo sus marcas |

## API REST (backend)

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | Pública | `{email, password}` → `{token, tipo, expiraEnSegundos, roles}` (JWT HS256, 30 min) |
| POST | `/api/auth/registro` | Pública | `{nombre, email, password}` → usuario creado (contraseña con BCrypt) |
| POST | `/api/auth/registro-empresa` | Pública | `{nombre, email, password}` → cuenta con rol EMPRESA (EFT) |
| POST | `/api/auth/renovar` | JWT | Entrega un token nuevo y revoca el anterior; vuelve a leer los roles; sesión máxima de 8 horas (EFT) |
| POST | `/api/auth/logout` | JWT | Revoca el token (204); después responde 401 (EFT) |
| GET | `/api/eventos/inicio` | Pública | Recientes, populares y destacados |
| GET | `/api/eventos/filtros` | Pública | Valores disponibles para los filtros |
| GET | `/api/eventos?nombre&categoria&juego&ciudad&modalidad&desde` | Pública | Búsqueda (solo datos de resumen) |
| GET | `/api/eventos/{id}` | JWT | Detalle completo del evento |
| GET/PUT | `/api/perfil` | JWT | Perfil del usuario dueño del token |
| POST | `/api/eventos` | JWT | Publicar evento (el autor es el dueño del token) |
| POST | `/api/eventos/{id}/fotos` | JWT, autor o ADMIN | Foto multipart; se valida el contenido real y se recodifica |
| GET | `/api/eventos/{id}/fotos/{fotoId}` | JWT | Imagen (image/jpeg o image/png) |
| POST | `/api/eventos/{id}/videos` | JWT, autor o ADMIN | `{url, titulo}`: solo enlaces https de YouTube |
| POST | `/api/eventos/{id}/comentarios` | JWT | `{texto}` (2 a 500 caracteres) |
| PUT | `/api/eventos/{id}/valoracion` | JWT | `{estrellas}` (1 a 5, una por usuario) |
| POST | `/api/eventos/{id}/compartir` | JWT | `{destino: SITIO/X/FACEBOOK/WHATSAPP, mensaje}` |
| GET | `/api/eventos/compartidos` | JWT | Lo último compartido en el sitio |
| POST | `/api/eventos/{id}/comentarios/{comentarioId}/reporte` | JWT | Reportar un comentario ajeno (400 si es propio, 409 si se repite) |
| GET/POST | `/api/admin/usuarios` | JWT + ADMIN | Listar usuarios / crear usuario o administrador |
| PUT | `/api/admin/usuarios/{id}/rol` | JWT + ADMIN | `{rol: USER/ADMIN}` (no sobre la propia cuenta ni dejando el sitio sin admins) |
| PUT | `/api/admin/usuarios/{id}/estado` | JWT + ADMIN | `{activo}` (desactivar en vez de borrar) |
| GET | `/api/admin/comentarios` | JWT + ADMIN | Bandeja de moderación |
| PUT | `/api/admin/comentarios/{id}` | JWT + ADMIN | `{estado: PUBLICADO/OCULTO, motivo}` |
| GET | `/api/publicidad?seccion=INICIO/BUSQUEDA/DETALLE_EVENTO` | Pública | Avisos activos de la sección (EFT) |
| GET | `/api/publicidad/eventos/{id}` | Pública | Marcas presentes en un evento (EFT) |
| GET/POST | `/api/empresa/marcas` | JWT + EMPRESA | Marcas de la empresa dueña del token / registrar marca (máximo 10) (EFT) |
| PUT | `/api/empresa/marcas/{id}` | JWT + EMPRESA | Editar una marca propia; la de otra empresa responde 404 (EFT) |

Los comentarios y mensajes compartidos pasan por un filtro de moderación (lenguaje ofensivo, discurso de odio, amenazas y contenido ilegal) que se aplica igual a usuarios y administradores.

Todas las peticiones POST y PUT a la API exigen además el token CSRF *double submit cookie*: el mismo valor aleatorio en la cookie `XSRF-TOKEN` y en el header `X-XSRF-TOKEN` (el frontend lo envía automáticamente).

## Pruebas automatizadas y cobertura (Sumativa 3 y EFT)

Una clase de prueba por cada clase (JUnit 5, Mockito, AssertJ, MockMvc y `@DataJpaTest` con H2). Las pruebas no
necesitan MySQL ni los certificados del sitio: usan H2 en memoria y un certificado exclusivo de pruebas
(`eventos-gamer/src/test/resources/tls`).

```bash
cd eventos-gamer-api && ./mvnw verify   # EFT: ver cobertura/03_eft (resultado final)
cd eventos-gamer     && ./mvnw verify
```

`verify` ejecuta la regla `check` de JaCoCo: la construcción falla si la cobertura de instrucciones o de líneas baja
del 90 %. Reporte en `target/site/jacoco/index.html`. Incluye pruebas de sesgo y ética (nombres diversos, falsos
positivos del filtro, mismas reglas para todos los roles, privacidad) detalladas en `cobertura/mapa_pruebas_*.md`.

## Sumativa 2: análisis estático y de dependencias

**Base de datos.** En una instalación nueva, `04_sumativa2.sql` se ejecuta solo (carpeta `db/`). Sobre una base existente se aplica sin borrar datos:

```powershell
Get-Content eventos-gamer-api\db\04_sumativa2.sql -Raw | docker exec -i eventos-db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"'
```

**SonarQube** (Community Build, http://localhost:9000):

```powershell
docker compose -f sonar/docker-compose.sonar.yml up -d
# En cada proyecto (el token se genera en SonarQube y no se guarda en el código):
.\mvnw.cmd -B clean org.jacoco:jacoco-maven-plugin:0.8.16:prepare-agent verify org.jacoco:jacoco-maven-plugin:0.8.16:report `
  org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> `
  -Dsonar.projectKey=eventos-gamer-api -Dsonar.sources=src/main/java,src/main/resources,pom.xml,Dockerfile,db
```

**OWASP Dependency-Check** (plugin declarado en ambos `pom.xml`): `.\mvnw.cmd dependency-check:check` (la primera ejecución descarga la base del NVD).

Resultado final: 0 issues abiertos y Quality Gate aprobado en ambos proyectos; 0 dependencias vulnerables (se actualizó `mysql-connector-j` de 9.7.0 a 26.10.0). Pruebas automatizadas en esa entrega: 19 en el backend y 57 en el frontend.