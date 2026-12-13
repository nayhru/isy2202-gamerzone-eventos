package cl.duoc.eventosgamer.model;

public enum Modalidad {
    PRESENCIAL("Presencial"),
    ONLINE("Online");

    private final String etiqueta;

    Modalidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
