package cl.duoc.eventosgamer.api.controller;

import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import cl.duoc.eventosgamer.api.dto.Dtos.ErrorDto;
import jakarta.validation.ConstraintViolationException;

// Respuestas de error uniformes y sin detalles internos (sin trazas, clases ni SQL).
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorDto> estado(ResponseStatusException e) {
        HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
        return respuesta(status, e.getReason() != null ? e.getReason() : status.getReasonPhrase());
    }

    // Corrección ZAP (CWE-388): las violaciones de validación de parámetros respondían 500; ahora son 400.
    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            ConstraintViolationException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            InvalidParameterException.class})
    public ResponseEntity<ErrorDto> entradaInvalida(Exception e) {
        return respuesta(HttpStatus.BAD_REQUEST, "Datos de entrada inválidos");
    }

    // Archivos: partes faltantes o multipart mal formado son errores del cliente, no del servidor.
    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public ResponseEntity<ErrorDto> archivoInvalido(Exception e) {
        if (e instanceof MaxUploadSizeExceededException) {
            return respuesta(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera el tamaño máximo permitido");
        }
        return respuesta(HttpStatus.BAD_REQUEST, "Datos de entrada inválidos");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorDto> noEncontrado(NoResourceFoundException e) {
        return respuesta(HttpStatus.NOT_FOUND, "Recurso no encontrado");
    }

    // Corrección ZAP EFT (CWE-388): un método HTTP no admitido en una ruta existente (por ejemplo GET a una ruta
    // que solo acepta PUT) caía en el manejador genérico y respondía 500. Es un error del cliente: 405.
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorDto> metodoNoPermitido(HttpRequestMethodNotSupportedException e) {
        return respuesta(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido");
    }

    // Corrección EFT (CWE-388): tipo de contenido no soportado (415) o formato de respuesta no aceptable (406).
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorDto> tipoNoSoportado(HttpMediaTypeNotSupportedException e) {
        return respuesta(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorDto> noAceptable(HttpMediaTypeNotAcceptableException e) {
        return respuesta(HttpStatus.NOT_ACCEPTABLE, "Formato de respuesta no disponible");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDto> inesperado(Exception e) {
        log.error("Error no controlado", e);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado");
    }

    private static ResponseEntity<ErrorDto> respuesta(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(new ErrorDto(status.value(), status.getReasonPhrase(), mensaje));
    }
}
