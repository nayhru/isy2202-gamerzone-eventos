# Análisis estático con SonarQube: análisis final ("después")

Fecha de ejecución: 22-11-2026, entre las 21:17 y las 21:20 (hora local, UTC-3).
Proyectos analizados: `eventos-gamer` (frontend) y `eventos-gamer-api` (backend REST con JWT).
Herramienta: SonarQube Community Build 26.11.0.134175, perfil "Sonar way core" y Quality Gate "Sonar way"
(sin cambios respecto del análisis "antes"; no se excluyó ningún archivo del análisis ni de la cobertura).

Este análisis corresponde al código con las funcionalidades de la Sumativa 2 terminadas y con todas las
correcciones aplicadas. La línea base está en `../01_antes/RESUMEN.md` y la iteración intermedia en
`../02_despues_funcionalidades/RESUMEN.md`.

## 1. Comandos utilizados

Los mismos de `01_antes/RESUMEN.md` (pruebas + JaCoCo + escáner Maven, sin `-DskipTests`). La línea de comando
exacta de cada ejecución está al inicio de `scan_frontend.log` y `scan_backend.log` (con el token reemplazado por
`<TOKEN>`). Las exportaciones se hicieron con la Web API: `api/issues/search` (`issueStatuses=OPEN,CONFIRMED` para
los abiertos e `issueStatuses=FIXED` para los corregidos), `api/measures/component`,
`api/qualitygates/project_status`, `api/project_analyses/search` y `api/measures/search_history`.

Nota sobre los estados: en esta versión de SonarQube el parámetro `issueStatuses` acepta `OPEN`, `CONFIRMED`,
`FALSE_POSITIVE`, `ACCEPTED`, `FIXED` e `IN_SANDBOX`. El antiguo estado `CLOSED` quedó dentro de `FIXED`, por eso
los archivos `issues_cerrados_*.json` se exportaron con `issueStatuses=FIXED` (equivale a `resolved=true`, que da el
mismo total). No hay issues marcados como `FALSE_POSITIVE` ni `ACCEPTED`: todo lo corregido se corrigió en el código.

## 2. Resultado de las pruebas

| Proyecto | Pruebas antes | Pruebas después | Fallidas | Con error | Omitidas | Build |
|---|---|---|---|---|---|---|
| Frontend | 13 | **57** (21 en `EventosGamerApplicationTests` + 36 en `BackendClientTest`) | 0 | 0 | 0 | BUILD SUCCESS |
| Backend | 11 | **19** | 0 | 0 | 0 | BUILD SUCCESS |

`BackendClientTest` (nueva) prueba el cliente HTTPS real del frontend contra una API simulada local
(`HttpsServer` del JDK con el certificado de desarrollo del proyecto). Verifica TLS con el truststore propio, el
envío del JWT en `Authorization: Bearer`, el CSRF *double submit cookie* (header `X-XSRF-TOKEN` igual a la cookie
`XSRF-TOKEN`, con un valor nuevo en cada llamada), el rechazo de URL `http://` y la traducción de errores HTTP
(401, 403, 404, 409, 429, 500, 400/413 de validación y servicio caído → 503) a mensajes genéricos.

## 3. Frontend (`eventos-gamer-frontend`): antes y después

| Métrica | Antes (20:38) | Después (21:18) |
|---|---|---|
| Quality Gate | Passed (OK) ¹ | **Passed (OK)** |
| Issues abiertos | 9 | **0** |
| Bugs (tipo clásico) | 8 | 0 |
| Vulnerabilidades | 0 | 0 |
| Code smells | 1 | 0 |
| Security Hotspots | 0 | 0 |
| Rating de seguridad | A | A |
| Rating de confiabilidad | C | **A** |
| Rating de mantenibilidad | A | A |
| Deuda técnica | 5 min | 0 min |
| Cobertura total (líneas / ramas) | 42,7 % (47,2 % / 26,9 %) | **80,5 %** (84,3 % / 68,3 %) |
| Cobertura de código nuevo | — (primer análisis) | **90,4 %** (líneas 94,5 % / ramas 78,4 %) |
| Duplicación | 0,0 % | 0,0 % |
| Líneas de código (ncloc) | 1.654 | 2.370 |

Condiciones del Quality Gate en el análisis final: `new_coverage` 90,4 % (mínimo 80 %) OK;
`new_duplicated_lines_density` 0,0 % (máximo 3 %) OK; `new_violations` 0 (máximo 0) OK.

## 4. Backend (`eventos-gamer-api`): antes y después

| Métrica | Antes (20:36) | Después (21:19) |
|---|---|---|
| Quality Gate | Passed (OK) ¹ | **Passed (OK)** |
| Issues abiertos | 2 | **0** |
| Bugs (tipo clásico) | 0 | 0 |
| Vulnerabilidades | 1 (CRITICAL) | **0** |
| Code smells | 1 | 0 |
| Security Hotspots | 0 | 0 |
| Rating de seguridad | **D** | **A** |
| Rating de confiabilidad | C | **A** |
| Rating de mantenibilidad | A | A |
| Deuda técnica | 20 min | 0 min |
| Cobertura total (líneas / ramas) | 64,6 % (65,4 % / 60,0 %) | **82,2 %** (86,6 % / 68,3 %) |
| Cobertura de código nuevo | — (primer análisis) | **87,0 %** (líneas 94,4 % / ramas 71,3 %) |
| Duplicación | 0,0 % | 0,0 % |
| Líneas de código (ncloc) | 1.140 | 1.962 |

Condiciones del Quality Gate en el análisis final: `new_coverage` 87,0 % (mínimo 80 %) OK;
`new_duplicated_lines_density` 0,0 % (máximo 3 %) OK; `new_violations` 0 (máximo 0) OK.

¹ En el primer análisis "Sonar way" solo evalúa código nuevo y aún no lo hay, por eso aparece Passed aunque el
backend tuviera rating D en seguridad. En el análisis intermedio (21:03) ambos proyectos quedaron en **Failed**.

## 5. Historial de análisis

### Frontend

| Hora | Issues | Bugs | Vuln. | Code smells | Cobertura | Pruebas | Quality Gate |
|---|---|---|---|---|---|---|---|
| 20:38 (antes) | 9 | 8 | 0 | 1 | 42,7 % | 13 | OK |
| 21:03 (funcionalidades nuevas) | 0 | 0 | 0 | 0 | 46,4 % | 18 | ERROR (cobertura de código nuevo) |
| 21:09 | 0 | 0 | 0 | 0 | 46,1 % | 18 | ERROR (cobertura de código nuevo) |
| 21:14 | 0 | 0 | 0 | 0 | 55,1 % | 21 | ERROR (cobertura de código nuevo) |
| 21:18 (final) | 0 | 0 | 0 | 0 | **80,5 %** | **57** | **OK** |

### Backend

| Hora | Issues | Bugs | Vuln. | Code smells | Cobertura | Pruebas | Quality Gate |
|---|---|---|---|---|---|---|---|
| 20:36 (antes) | 2 | 0 | 1 | 1 | 64,6 % | 11 | OK |
| 21:02 (funcionalidades nuevas) | 2 | 1 | 1 | 0 | 75,9 % | 16 | ERROR |
| 21:09 | 1 | 1 | 0 | 0 | 75,9 % | 16 | ERROR |
| 21:13 | 0 | 0 | 0 | 0 | 82,2 % | 19 | OK |
| 21:19 (final) | 0 | 0 | 0 | 0 | **82,2 %** | **19** | **OK** |

Fuente: `historial_*.json` y `analisis_*.json`; capturas `04_*_actividad.png`.

## 6. Issues corregidos

### Frontend (9 issues, todos cerrados en el análisis de las 21:03)

| # | Regla | Calidad / severidad | Mensaje | Archivo:línea (al detectarse) | Corrección |
|---|---|---|---|---|---|
| 1 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/admin-usuarios.html:3` | `<title>` de respaldo dentro del `<head th:replace>` |
| 2 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/error.html:3` | Ídem |
| 3 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/evento-detalle.html:3` | Ídem |
| 4 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/eventos.html:4` | Ídem |
| 5 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/home.html:4` | Ídem |
| 6 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/login.html:3` | Ídem |
| 7 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/perfil.html:3` | Ídem |
| 8 | `Web:PageWithoutTitleCheck` | Reliability / MEDIUM | Add a `<title>` tag to this page. | `src/main/resources/templates/registro.html:3` | Ídem |
| 9 | `Web:S9379` | Reliability / MEDIUM; Maintainability / LOW | Remove this "autofocus" attribute, as it can reduce usability and accessibility for users. | `src/main/resources/templates/login.html:20` | Se quitó el atributo `autofocus` |

### Backend (5 issues)

| # | Regla | Calidad / severidad | Mensaje | Archivo:línea (al detectarse) | Detectado → cerrado | Corrección |
|---|---|---|---|---|---|---|
| 1 | `java:S4502` (CWE-352) | Security / HIGH (Vulnerability / CRITICAL) | Make sure disabling Spring Security's CSRF protection is safe here. | `src/main/java/cl/duoc/eventosgamer/api/security/SecurityConfig.java:36` | 20:36 → 21:02 | Se dejó de usar `csrf.disable()` (primer intento) |
| 2 | `java:S8786` | Reliability / MEDIUM | Simplify this regular expression to reduce its runtime, as it has super-linear performance due to backtracking. | `src/test/java/cl/duoc/eventosgamer/api/EventosGamerApiApplicationTests.java:48` | 20:36 → 21:02 | El token se lee con JsonPath en vez de una expresión regular |
| 3 | `java:S4502` (CWE-352) | Security / HIGH (Vulnerability / CRITICAL) | Make sure disabling Spring Security's CSRF protection is safe here. | `src/main/java/cl/duoc/eventosgamer/api/security/SecurityConfig.java:41` | 21:02 → 21:09 | Protección CSRF completa con `CookieCsrfTokenRepository` (*double submit cookie*); el frontend envía el header `X-XSRF-TOKEN` y la cookie `XSRF-TOKEN` en cada llamada |
| 4 | `java:S6218` | Reliability / MEDIUM | Override equals, hashCode and toString to consider array's content in the method | `src/main/java/cl/duoc/eventosgamer/api/service/ImagenSegura.java:27` | 21:02 → 21:09 | El `record` con arreglo de bytes pasó a ser una clase que guarda y entrega copias |
| 5 | `java:S8745` | Reliability / MEDIUM; Maintainability / LOW | Only one method in a class should be annotated @BeforeEach. | `src/test/java/cl/duoc/eventosgamer/api/EventosGamerApiApplicationTests.java:49` | 21:09 → 21:13 | Un solo método `@BeforeEach` por clase de prueba |

Los issues 3, 4 y 5 aparecieron con el código nuevo (iteración intermedia) y se corrigieron antes del análisis final.
El issue 1 y el 3 son la misma regla en el mismo archivo: SonarQube abrió uno nuevo cuando cambió la línea,
porque el primer intento (exigir CSRF solo a peticiones con cookies) seguía contando como protección desactivada.

## 7. Observaciones

- Ambos análisis finales muestran la advertencia "SCM provider autodetection failed": la carpeta del proyecto no
  es un repositorio Git, así que no hay datos de autor por línea. No afecta los resultados.
- La cobertura del frontend subió de forma legítima (pruebas nuevas sobre `BackendClient`, la clase que antes se
  simulaba con un mock); no se excluyeron archivos de la cobertura ni se cambió el Quality Gate.
- Siguen vigentes las limitaciones de `01_antes/RESUMEN.md`: sin análisis de taint en Community Build y base H2 embebida.

## 8. Archivos de evidencia (`sonar/03_final/`)

| Archivo | Contenido |
|---|---|
| `scan_frontend.log`, `scan_backend.log` | Consola completa del análisis final (token reemplazado por `<TOKEN>`) |
| `issues_frontend.json`, `issues_backend.json` | Issues abiertos (`OPEN,CONFIRMED`): 0 en ambos |
| `issues_cerrados_frontend.json`, `issues_cerrados_backend.json` | Issues corregidos (`FIXED`): 9 y 5 |
| `measures_frontend.json`, `measures_backend.json` | Cobertura (total y de código nuevo), ratings, bugs, vulnerabilidades, code smells, duplicación, ncloc, pruebas |
| `qualitygate_frontend.json`, `qualitygate_backend.json` | Estado del Quality Gate y sus condiciones |
| `analisis_frontend.json`, `analisis_backend.json` | Lista de análisis con sus eventos (cambios de Quality Gate) |
| `historial_frontend.json`, `historial_backend.json` | Evolución de las métricas en cada análisis |
| `01_proyectos.png` | Listado de proyectos |
| `02_frontend_overview.png`, `02_backend_overview.png` | Resumen de cada proyecto (Quality Gate Passed) |
| `03_frontend_issues.png`, `03_backend_issues.png` | Issues abiertos (0) |
| `04_frontend_actividad.png`, `04_backend_actividad.png` | Página Activity con el historial de análisis |
| `05_frontend_issues_corregidos.png`, `05_backend_issues_corregidos.png` | Issues con estado Fixed |
