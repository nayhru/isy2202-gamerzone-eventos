package cl.duoc.eventosgamer.model;

public enum Categoria {
    ESPORTS("eSports"),
    LAN_PARTY("LAN Party"),
    CONVENCION("Convención"),
    RETRO("Retro gaming"),
    INDIE("Indie y desarrollo");

    private final String etiqueta;

    Categoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
