package cl.duoc.eventosgamer.api.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

// Moderación automática de textos publicados por usuarios (S7: evitar comentarios ofensivos o ilegales).
//
// Criterios de diseño para no introducir sesgos:
// - Se compara por PALABRAS completas, no por fragmentos: "computadora" o "disputa" no se bloquean
//   aunque contengan una grosería (el clásico falso positivo de los filtros por subcadena).
// - Se normalizan tildes, mayúsculas, letras repetidas, números usados como letras (l33t) y letras
//   separadas por puntos o espacios, para que el filtro no dependa de cómo escribe cada persona.
// - Se aplica igual a todos los roles: un ADMIN no queda exento.
// - Expresiones coloquiales chilenas que no son insultos por sí mismas (por ejemplo "weón") no se bloquean.
// - Al usuario se le informa la categoría del problema, nunca se le acusa ni se repite el texto.
@Service
public class ModeracionService {

    public enum Categoria {
        LENGUAJE_OFENSIVO("lenguaje ofensivo"),
        DISCURSO_DE_ODIO("discurso de odio o discriminación"),
        AMENAZA("amenazas o incitación a la violencia"),
        CONTENIDO_ILEGAL("contenido ilegal");

        private final String descripcion;

        Categoria(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    // Palabras completas (ya normalizadas: sin tildes, en minúscula y sin letras repetidas).
    private static final Map<String, Categoria> PALABRAS = Map.ofEntries(
            Map.entry("conchetumare", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("conchesumadre", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("ctm", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("culiao", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("culiado", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("puta", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("puto", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("mierda", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("imbecil", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("maricon", Categoria.DISCURSO_DE_ODIO),
            Map.entry("sudaca", Categoria.DISCURSO_DE_ODIO));
    // "retrasado" se retiró de la lista porque las pruebas mostraron un falso positivo
    // ("el torneo fue retrasado una hora"): una palabra con usos legítimos no se bloquea sola.

    // Frases (secuencias de palabras normalizadas).
    private static final Map<String, Categoria> FRASES = Map.ofEntries(
            Map.entry("hijo de puta", Categoria.LENGUAJE_OFENSIVO),
            Map.entry("te voy a matar", Categoria.AMENAZA),
            Map.entry("los voy a matar", Categoria.AMENAZA),
            Map.entry("vendo droga", Categoria.CONTENIDO_ILEGAL),
            Map.entry("vendo cocaina", Categoria.CONTENIDO_ILEGAL),
            Map.entry("vendo marihuana", Categoria.CONTENIDO_ILEGAL),
            Map.entry("cuentas robadas", Categoria.CONTENIDO_ILEGAL),
            Map.entry("tarjetas clonadas", Categoria.CONTENIDO_ILEGAL),
            Map.entry("vendo cheats", Categoria.CONTENIDO_ILEGAL));

    private static final Map<Character, Character> LEET = Map.of(
            '0', 'o', '1', 'i', '3', 'e', '4', 'a', '5', 's', '7', 't', '@', 'a', '$', 's');

    // Palabras que se mantienen aunque al normalizar se parezcan a una de la lista (protección explícita).
    private static final Set<String> PERMITIDAS = Set.of("weon", "weona", "huevon", "computadora", "disputa", "reputacion");

    public record Resultado(boolean permitido, Categoria categoria) {

        public static Resultado aceptado() {
            return new Resultado(true, null);
        }

        public String mensaje() {
            return permitido ? "" : "Tu texto no se publicó porque infringe las normas de la comunidad ("
                    + categoria.getDescripcion() + ")";
        }
    }

    // Las listas pasan por la misma normalización que los textos, así ambas se comparan en la misma forma.
    private static final Map<String, Categoria> PALABRAS_NORMALIZADAS = normalizarClaves(PALABRAS);
    private static final Map<String, Categoria> FRASES_NORMALIZADAS = normalizarClaves(FRASES);

    private static Map<String, Categoria> normalizarClaves(Map<String, Categoria> origen) {
        Map<String, Categoria> destino = new java.util.HashMap<>();
        origen.forEach((k, v) -> destino.put(String.join(" ", palabras(k)), v));
        return Map.copyOf(destino);
    }

    public Resultado revisar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Resultado.aceptado();
        }
        List<String> palabras = palabras(texto);
        for (String p : palabras) {
            if (!PERMITIDAS.contains(p) && PALABRAS_NORMALIZADAS.containsKey(p)) {
                return new Resultado(false, PALABRAS_NORMALIZADAS.get(p));
            }
        }
        String unido = " " + String.join(" ", palabras) + " ";
        return FRASES_NORMALIZADAS.entrySet().stream()
                .filter(f -> unido.contains(" " + f.getKey() + " "))
                .map(f -> new Resultado(false, f.getValue()))
                .findFirst()
                .orElse(Resultado.aceptado());
    }

    public Optional<Categoria> categoria(String texto) {
        return Optional.ofNullable(revisar(texto).categoria());
    }

    // Normaliza y separa en palabras. Une letras sueltas consecutivas ("p.u.t.a" -> "puta").
    static List<String> palabras(String texto) {
        String base = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        StringBuilder sb = new StringBuilder(base.length());
        for (char c : base.toCharArray()) {
            sb.append(LEET.getOrDefault(c, c));
        }
        List<String> crudas = new ArrayList<>();
        for (String t : sb.toString().split("[^a-zñ]+")) {
            if (!t.isEmpty()) {
                crudas.add(sinRepetidas(t));
            }
        }
        List<String> resultado = new ArrayList<>();
        StringBuilder letras = new StringBuilder();
        for (String t : crudas) {
            if (t.length() == 1) {
                letras.append(t);
                continue;
            }
            if (letras.length() > 0) {
                resultado.add(sinRepetidas(letras.toString()));
                letras.setLength(0);
            }
            resultado.add(t);
        }
        if (letras.length() > 0) {
            resultado.add(sinRepetidas(letras.toString()));
        }
        return resultado;
    }

    // "puuuuta" -> "puta". Se aplica igual a la lista, así que no afecta palabras con letras dobles legítimas.
    static String sinRepetidas(String palabra) {
        StringBuilder sb = new StringBuilder(palabra.length());
        char anterior = 0;
        for (char c : palabra.toCharArray()) {
            if (c != anterior) {
                sb.append(c);
            }
            anterior = c;
        }
        return sb.toString();
    }
}
