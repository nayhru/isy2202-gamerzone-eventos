package cl.duoc.eventosgamer.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Opciones cerradas del perfil. La API valida los mismos valores (lista blanca en ambas capas).
public final class Catalogos {

    public static final Map<String, String> AVATARES = new LinkedHashMap<>();
    public static final List<String> JUEGOS = List.of(
            "League of Legends", "Valorant", "Counter-Strike 2", "Fortnite", "Minecraft",
            "EA Sports FC", "Street Fighter 6", "Tekken 8", "Rocket League", "Dota 2",
            "Overwatch 2", "Super Smash Bros. Ultimate");

    // Juegos aceptados al publicar un evento (los mismos que acepta la API).
    public static final List<String> JUEGOS_EVENTO = java.util.stream.Stream
            .concat(JUEGOS.stream(), java.util.stream.Stream.of("Varios")).toList();

    static {
        AVATARES.put("dragon", "🐉");
        AVATARES.put("robot", "🤖");
        AVATARES.put("ninja", "🥷");
        AVATARES.put("astronauta", "🚀");
        AVATARES.put("mago", "🧙");
        AVATARES.put("alien", "👾");
    }

    private Catalogos() {
    }
}
