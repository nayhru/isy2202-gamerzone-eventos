package cl.duoc.eventosgamer.model;

// Secciones del sitio donde una empresa puede mostrar su publicidad (mismos valores que la API).
public enum SeccionPublicidad {
    INICIO("Página de inicio"),
    BUSQUEDA("Búsqueda de eventos"),
    DETALLE_EVENTO("Detalle de cada evento");

    private final String etiqueta;

    SeccionPublicidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
