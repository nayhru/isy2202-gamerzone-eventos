package cl.duoc.eventosgamer.backend;

// Respuesta de error de la API, con su código HTTP. El mensaje es apto para mostrar al usuario.
public class BackendException extends RuntimeException {

    private final int status;

    public BackendException(int status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public boolean noAutorizado() {
        return status == 401;
    }
}
