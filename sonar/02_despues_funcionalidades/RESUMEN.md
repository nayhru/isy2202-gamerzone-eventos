# Análisis estático con SonarQube: segundo análisis (código con las funcionalidades nuevas)

Fecha de ejecución: 22-11-2026, cerca de las 21:03 (hora local).
Estado del código: funcionalidades de la Sumativa 2 ya implementadas (publicar eventos, fotos y videos,
compartir, comentar y valorar) y primeras correcciones aplicadas a lo encontrado en el análisis "antes":

- `Web:PageWithoutTitleCheck` (8 plantillas): se agregó un `<title>` de respaldo dentro del `<head th:replace>`.
- `Web:S9379` (`autofocus` en `login.html`): se quitó el atributo.
- `java:S8786` (regex con retroceso en las pruebas): el token se lee con JsonPath.
- `java:S4502` (CSRF desactivado en la API): primer intento, exigir CSRF solo a peticiones con cookies
  mediante `requireCsrfProtectionMatcher`.

Comandos: los mismos de `01_antes/RESUMEN.md` (logs en `scan_backend.log` y `scan_frontend.log`).

## Resultado

| Proyecto | Issues abiertos | Vulnerabilidades | Bugs | Code smells | Cobertura | Quality Gate |
|---|---|---|---|---|---|---|
| Frontend | **0** | 0 | 0 | 0 | 46,4 % | ERROR (cobertura de código nuevo < 80 %) |
| Backend API | **2** | 1 | 1 | 0 | 75,9 % | ERROR (seguridad, confiabilidad y cobertura de código nuevo) |

Issues abiertos del backend:

| Regla | Calidad / severidad | Severidad clásica | Archivo:línea | Mensaje |
|---|---|---|---|---|
| `java:S4502` (CWE-352) | SECURITY / HIGH | **CRITICAL** (vulnerabilidad) | `security/SecurityConfig.java:41` | Make sure disabling Spring Security's CSRF protection is safe here. |
| `java:S6218` | RELIABILITY / MEDIUM | MAJOR (bug) | `service/ImagenSegura.java:27` | Override equals, hashCode and toString to consider array's content in the method |

Conclusión de esta iteración: las 10 observaciones del análisis "antes" que correspondían a plantillas y pruebas
quedaron cerradas, pero la vulnerabilidad crítica `java:S4502` **persistió**. SonarQube considera que configurar un
`requireCsrfProtectionMatcher` equivale a desactivar parcialmente la protección, así que se cambió la estrategia
(protección CSRF completa con el patrón *double submit cookie*). El código nuevo introdujo además el bug `java:S6218`
(un `record` que contiene un arreglo de bytes). Ambos se corrigen en el análisis final (`03_final`).
