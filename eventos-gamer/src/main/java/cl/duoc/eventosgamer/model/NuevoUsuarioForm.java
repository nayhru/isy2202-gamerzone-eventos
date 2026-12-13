package cl.duoc.eventosgamer.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Formulario del administrador para crear cuentas (S6). Mismas reglas que el registro público:
// nombres con tildes, ñ, apóstrofos y guiones son válidos (no se discrimina por la forma del nombre).
public class NuevoUsuarioForm {

    @NotBlank(message = "Ingresa el nombre")
    @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres")
    @Pattern(regexp = "^[\\p{L} '’.-]*$", message = "El nombre solo puede tener letras, espacios, apóstrofos, puntos y guiones")
    private String nombre;

    @NotBlank(message = "Ingresa el correo")
    @Email(message = "Correo no válido")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String email;

    @NotBlank(message = "Ingresa una contraseña")
    @Size(min = 8, max = 64, message = "La contraseña debe tener entre 8 y 64 caracteres")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "La contraseña debe tener letras y números")
    private String password;

    private String rol = "USER";

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}
