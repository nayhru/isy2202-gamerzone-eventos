package cl.duoc.eventosgamer.model;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Formulario "Publicar evento". Se valida aquí y de nuevo en la API (validación en ambas capas).
public class EventoForm {

    @NotBlank(message = "Ingresa el nombre del evento")
    @Size(min = 5, max = 120, message = "El nombre debe tener entre 5 y 120 caracteres")
    private String nombre;

    @NotBlank(message = "Ingresa un resumen")
    @Size(min = 10, max = 255, message = "El resumen debe tener entre 10 y 255 caracteres")
    private String resumen;

    @NotBlank(message = "Ingresa una descripción")
    @Size(min = 20, max = 2000, message = "La descripción debe tener entre 20 y 2000 caracteres")
    private String descripcion;

    @NotNull(message = "Elige una categoría")
    private Categoria categoria;

    @NotBlank(message = "Elige un juego")
    private String juego;

    @NotNull(message = "Elige una modalidad")
    private Modalidad modalidad;

    @NotNull(message = "Ingresa la fecha")
    @FutureOrPresent(message = "La fecha no puede estar en el pasado")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Ingresa la hora")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime hora;

    @NotBlank(message = "Ingresa la ciudad")
    @Size(max = 60, message = "Máximo 60 caracteres")
    @Pattern(regexp = "^[\\p{L} .'’-]*$", message = "La ciudad solo puede tener letras")
    private String ciudad;

    @Size(max = 200, message = "Máximo 200 caracteres")
    private String direccion;

    @Size(max = 200, message = "Máximo 200 caracteres")
    @Pattern(regexp = "^(https://[^\\s<>\"']+)?$", message = "El enlace debe comenzar con https://")
    private String enlaceTransmision;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getResumen() {
        return resumen;
    }

    public void setResumen(String resumen) {
        this.resumen = resumen;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public String getJuego() {
        return juego;
    }

    public void setJuego(String juego) {
        this.juego = juego;
    }

    public Modalidad getModalidad() {
        return modalidad;
    }

    public void setModalidad(Modalidad modalidad) {
        this.modalidad = modalidad;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHora() {
        return hora;
    }

    public void setHora(LocalTime hora) {
        this.hora = hora;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getEnlaceTransmision() {
        return enlaceTransmision;
    }

    public void setEnlaceTransmision(String enlaceTransmision) {
        this.enlaceTransmision = enlaceTransmision;
    }
}
