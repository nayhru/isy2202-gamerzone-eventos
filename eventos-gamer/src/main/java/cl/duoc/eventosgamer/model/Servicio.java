package cl.duoc.eventosgamer.model;

public enum Servicio {
    ESTACIONAMIENTO("Estacionamiento", "🅿️"),
    LOCOMOCION("Locomoción colectiva", "🚌"),
    COMIDA("Servicio de comidas", "🍔"),
    ALOJAMIENTO("Alojamiento", "🏨");

    private final String etiqueta;
    private final String icono;

    Servicio(String etiqueta, String icono) {
        this.etiqueta = etiqueta;
        this.icono = icono;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getIcono() {
        return icono;
    }
}
