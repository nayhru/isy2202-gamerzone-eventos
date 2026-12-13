# Análisis estático con SonarQube: línea base ("antes")

Fecha de ejecución: 22-11-2026, entre las 20:30 y las 20:40 (hora local).
Proyectos analizados: `eventos-gamer` (frontend) y `eventos-gamer-api` (backend REST con JWT).
Este análisis corresponde al estado del código **antes** de aplicar correcciones.

## 1. Herramienta e instalación

| Elemento | Valor |
|---|---|
| Herramienta | SonarQube Community Build |
| Versión | **26.11.0.134175** (modo MQR, calidades de software) |
| Imagen Docker | `sonarqube:community` (ID `10e7572fa0b7`, 1,41 GB) |
| Contenedor | `sonarqube`, puerto `127.0.0.1:9000 -> 9000`, `restart: "no"` |
| Volúmenes persistentes | `sonarqube_data`, `sonarqube_extensions`, `sonarqube_logs` |
| Definición | `sonar/docker-compose.sonar.yml` |
| Escáner | `org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382` |
| Cobertura | `org.jacoco:jacoco-maven-plugin:0.8.16` (invocado por línea de comandos, sin editar los `pom.xml`) |
| JDK | GraalVM JDK 21.0.8 (`JAVA_HOME`) |
| Perfil de calidad | "Sonar way core" (por defecto) para Java, XML, Web, CSS y Docker |
| Quality Gate | "Sonar way" (por defecto) |

Evidencia: `instalacion.log` (salidas de `docker images`, `docker compose ps`, volúmenes, `api/server/version` y `api/system/status`).

## 2. Comandos utilizados

Instalación y arranque (desde la raíz del repositorio):

```powershell
docker pull sonarqube:community
docker compose -f sonar/docker-compose.sonar.yml up -d
docker compose -f sonar/docker-compose.sonar.yml ps
curl http://localhost:9000/api/system/status      # esperar "status":"UP"
```

Configuración inicial con la Web API (usuario `admin`; la contraseña nueva y el token se guardan solo en `sonar/.sonar-local.txt`, que está excluido en `sonar/.gitignore` y **no** va en la entrega):

```powershell
curl -u admin:admin -X POST "http://localhost:9000/api/users/change_password" `
     -d "login=admin&previousPassword=admin&password=<NUEVA_CLAVE>"
curl -u admin:<NUEVA_CLAVE> -X POST "http://localhost:9000/api/projects/create" `
     -d "project=eventos-gamer-frontend&name=GamerZone Eventos - Frontend&mainBranch=main"
curl -u admin:<NUEVA_CLAVE> -X POST "http://localhost:9000/api/projects/create" `
     -d "project=eventos-gamer-api&name=GamerZone Eventos - Backend API&mainBranch=main"
curl -u admin:<NUEVA_CLAVE> -X POST "http://localhost:9000/api/user_tokens/generate" `
     -d "name=isy2202-analisis-local&type=GLOBAL_ANALYSIS_TOKEN"
```

Análisis (pruebas + cobertura + escaneo). Frontend, dentro de `eventos-gamer\`:

```powershell
.\mvnw.cmd -B clean org.jacoco:jacoco-maven-plugin:0.8.16:prepare-agent verify `
  org.jacoco:jacoco-maven-plugin:0.8.16:report `
  org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar `
  -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> `
  -Dsonar.projectKey=eventos-gamer-frontend "-Dsonar.projectName=GamerZone Eventos - Frontend" `
  -Dsonar.sources=src/main/java,src/main/resources,pom.xml,Dockerfile
```

Backend, dentro de `eventos-gamer-api\`:

```powershell
.\mvnw.cmd -B clean org.jacoco:jacoco-maven-plugin:0.8.16:prepare-agent verify `
  org.jacoco:jacoco-maven-plugin:0.8.16:report `
  org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar `
  -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TOKEN> `
  -Dsonar.projectKey=eventos-gamer-api "-Dsonar.projectName=GamerZone Eventos - Backend API" `
  -Dsonar.sources=src/main/java,src/main/resources,pom.xml,Dockerfile,db
```

`sonar.sources` se amplió para que, además del Java, se analicen las plantillas Thymeleaf, el CSS, el `pom.xml` y el `Dockerfile` (por defecto el escáner Maven solo toma `src/main/java` y `pom.xml`).

Exportación de resultados con la Web API: `api/issues/search` (paginado, `additionalFields=_all`), `api/hotspots/search`, `api/measures/component` y `api/qualitygates/project_status`.

## 3. Resultado de las pruebas

| Proyecto | Pruebas | Fallidas | Con error | Omitidas | Build |
|---|---|---|---|---|---|
| Frontend | 13 | 0 | 0 | 0 | BUILD SUCCESS |
| Backend | 11 | 0 | 0 | 0 | BUILD SUCCESS |

No se usó `-DskipTests`.

## 4. Métricas generales

| Métrica | Frontend | Backend API |
|---|---|---|
| Quality Gate | Passed (OK) | Passed (OK) |
| Líneas de código (ncloc) | 1.654 | 1.140 |
| Issues totales | 9 | 2 |
| Seguridad: issues / rating | 0 / A | 1 / **D** |
| Confiabilidad: issues / rating | 9 / C | 1 / C |
| Mantenibilidad: issues / rating | 1 / A | 0 / A |
| Vulnerabilidades (tipo clásico) | 0 | 1 |
| Bugs (tipo clásico) | 8 | 0 |
| Code smells (tipo clásico) | 1 | 1 |
| Security Hotspots | 0 | 0 |
| Cobertura (líneas / ramas) | 42,7 % (47,2 % / 26,9 %) | 64,6 % (65,4 % / 60,0 %) |
| Duplicación | 0,0 % | 0,0 % |
| Deuda técnica | 5 min | 20 min |

Nota sobre el Quality Gate: en un primer análisis "Sonar way" solo evalúa el código nuevo, por eso ambos proyectos aparecen como Passed aunque el backend tenga rating D en seguridad.

## 5. Issues por calidad de software y severidad (modelo MQR)

### Frontend (`eventos-gamer-frontend`)

| Calidad | Blocker | High | Medium | Low | Info | Total |
|---|---|---|---|---|---|---|
| Security | 0 | 0 | 0 | 0 | 0 | 0 |
| Reliability | 0 | 0 | 9 | 0 | 0 | 9 |
| Maintainability | 0 | 0 | 0 | 1 | 0 | 1 |

(Un mismo issue puede tener impacto en más de una calidad: `Web:S9379` afecta Reliability/Medium y Maintainability/Low, por eso la suma es 10 y no 9.)

### Backend (`eventos-gamer-api`)

| Calidad | Blocker | High | Medium | Low | Info | Total |
|---|---|---|---|---|---|---|
| Security | 0 | **1** | 0 | 0 | 0 | 1 |
| Reliability | 0 | 0 | 1 | 0 | 0 | 1 |
| Maintainability | 0 | 0 | 0 | 0 | 0 | 0 |

## 6. Issues por tipo y severidad clásicos

| Proyecto | Tipo | Blocker | Critical | Major | Minor | Info |
|---|---|---|---|---|---|---|
| Frontend | Bug | 0 | 0 | 8 | 0 | 0 |
| Frontend | Code Smell | 0 | 0 | 1 | 0 | 0 |
| Frontend | Vulnerability | 0 | 0 | 0 | 0 | 0 |
| Backend | Vulnerability | 0 | **1** | 0 | 0 | 0 |
| Backend | Code Smell | 0 | 0 | 1 | 0 | 0 |
| Backend | Bug | 0 | 0 | 0 | 0 | 0 |

## 7. Security Hotspots por probabilidad de vulnerabilidad

| Proyecto | High | Medium | Low | Total |
|---|---|---|---|---|
| Frontend | 0 | 0 | 0 | 0 |
| Backend | 0 | 0 | 0 | 0 |

En SonarQube 26.x el concepto de Security Hotspot está obsoleto (la página lo indica: "The concept of Security Hotspots is deprecated"). Las reglas que antes generaban hotspots ahora se informan como issues de seguridad. Por ejemplo, el issue `java:S4502` del backend lleva la etiqueta `former-hotspot`.

## 8. Issues críticos, bloqueantes o de impacto alto

| # | Proyecto | Regla | Severidad | Mensaje | Archivo:línea |
|---|---|---|---|---|---|
| 1 | Backend | `java:S4502` (CSRF protections should not be disabled; CWE-352) | Security / HIGH (clásico: VULNERABILITY / CRITICAL) | Make sure disabling Spring Security's CSRF protection is safe here. | `src/main/java/cl/duoc/eventosgamer/api/security/SecurityConfig.java:36` |

No hay issues BLOCKER en ningún proyecto ni issues CRITICAL/HIGH en el frontend.

## 9. Issues de seguridad

| # | Proyecto | Regla | Severidad | Mensaje | Archivo:línea |
|---|---|---|---|---|---|
| 1 | Backend | `java:S4502` | Security / HIGH | Make sure disabling Spring Security's CSRF protection is safe here. | `src/main/java/cl/duoc/eventosgamer/api/security/SecurityConfig.java:36` |

Observación: el código desactiva CSRF en una API sin estado (`SessionCreationPolicy.STATELESS`) que se autentica con un JWT en la cabecera `Authorization`, y lo justifica en un comentario. Es un caso en que deshabilitar CSRF suele ser aceptable; queda pendiente decidir si se corrige o se marca como "Accepted / Safe" con justificación.

## 10. Listado completo de issues

### Frontend

| # | Regla | Calidad / severidad | Tipo clásico | Mensaje | Archivo:línea |
|---|---|---|---|---|---|
| 1 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/admin-usuarios.html:3` |
| 2 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/error.html:3` |
| 3 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/evento-detalle.html:3` |
| 4 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/eventos.html:4` |
| 5 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/home.html:4` |
| 6 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/login.html:3` |
| 7 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/perfil.html:3` |
| 8 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Bug / Major | Add a `<title>` tag to this page. | `src/main/resources/templates/registro.html:3` |
| 9 | `Web:S9379` | Reliability / MEDIUM; Maintainability / LOW | Code Smell / Major | Remove this "autofocus" attribute, as it can reduce usability and accessibility for users. | `src/main/resources/templates/login.html:20` |

Observación sobre los issues 1 a 8: las plantillas reemplazan su `<head>` con `th:replace="~{fragments :: head(...)}"` y el fragmento `head` de `fragments.html` sí define `<title>`. El analizador no resuelve los fragmentos de Thymeleaf, así que estos 8 hallazgos son probables falsos positivos.

### Backend

| # | Regla | Calidad / severidad | Tipo clásico | Mensaje | Archivo:línea |
|---|---|---|---|---|---|
| 1 | `java:S4502` | Security / HIGH | Vulnerability / Critical | Make sure disabling Spring Security's CSRF protection is safe here. | `src/main/java/cl/duoc/eventosgamer/api/security/SecurityConfig.java:36` |
| 2 | `java:S8786` | Reliability / MEDIUM | Code Smell / Major | Simplify this regular expression to reduce its runtime, as it has super-linear performance due to backtracking. | `src/test/java/cl/duoc/eventosgamer/api/EventosGamerApiApplicationTests.java:48` |

El issue 2 está en el código de pruebas, no en el código productivo.

## 11. Limitaciones del análisis

- SonarQube Community Build no incluye el análisis de taint (inyección SQL, XSS, etc.); el propio panel lo advierte ("Limited security analysis").
- La carpeta del proyecto no es un repositorio Git, así que no hay datos de SCM (autor, fecha de cada línea). Por la misma razón el detector de secretos revisa solo archivos de lenguajes reconocidos; los `.sql` y `.sh` de `eventos-gamer-api/db` no quedaron indexados.
- SonarQube usa la base de datos H2 embebida, que sirve para evaluación y no para producción.

## 12. Archivos de evidencia (`sonar/01_antes/`)

| Archivo | Contenido |
|---|---|
| `instalacion.log` | Imagen, contenedor, volúmenes, versión y estado de SonarQube |
| `scan_frontend.log`, `scan_backend.log` | Consola completa de cada ejecución (token reemplazado por `<TOKEN>`) |
| `issues_frontend.json`, `issues_backend.json` | Export de `api/issues/search` con impactos, severidades, tipos y reglas |
| `hotspots_frontend.json`, `hotspots_backend.json` | Export de `api/hotspots/search` |
| `measures_frontend.json`, `measures_backend.json` | Export de `api/measures/component` |
| `qualitygate_frontend.json`, `qualitygate_backend.json` | Export de `api/qualitygates/project_status` |
| `sonarqube_version.txt` | Salida de `api/server/version` |
| `01_proyectos.png` | Listado de proyectos en SonarQube |
| `02_frontend_overview.png`, `02_backend_overview.png` | Resumen de cada proyecto |
| `03_frontend_issues_todos.png`, `03_backend_issues_todos.png` | Lista completa de issues abiertos |
| `04_frontend_issues_security.png`, `04_backend_issues_security.png` | Issues filtrados por Security |
| `05_frontend_hotspots.png`, `05_backend_hotspots.png` | Página de Security Hotspots |
