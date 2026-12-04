package co.com.crediya.api.error;

import co.com.crediya.api.config.TraceIdFilter;
import co.com.crediya.model.exceptions.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Convierte toda excepción en una respuesta controlada: el cliente nunca ve trazas ni mensajes internos.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> manejarNegocio(BusinessException ex, HttpServletRequest request) {
        HttpStatus status = switch (ex.getTipo()) {
            case CORREO_YA_REGISTRADO -> HttpStatus.CONFLICT;
            case DATOS_INVALIDOS, ROL_NO_ENCONTRADO -> HttpStatus.BAD_REQUEST;
            case USUARIO_NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
        };
        log.warn("Error de negocio {} en {}: {}", ex.getTipo(), request.getRequestURI(), ex.getMessage());
        return construir(status, ex.getTipo().name(), ex.getMessage(), ex.getDetalles(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarCuerpoInvalido(HttpMessageNotReadableException ex,
                                                               HttpServletRequest request) {
        log.warn("Cuerpo de solicitud ilegible en {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        List<String> detalles = campoConError(ex)
                .map(campo -> List.of("El campo " + campo + " tiene un formato o tipo de dato inválido"))
                .orElse(List.of("El JSON enviado está mal formado"));
        return construir(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS",
                "El cuerpo de la solicitud no es válido", detalles, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> manejarTipoParametro(MethodArgumentTypeMismatchException ex,
                                                              HttpServletRequest request) {
        log.warn("Parámetro {} con tipo inválido en {}", ex.getName(), request.getRequestURI());
        return construir(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", "El parámetro de la URL no es válido",
                List.of("El parámetro " + ex.getName() + " debe ser numérico"), request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> manejarMediaType(HttpMediaTypeNotSupportedException ex,
                                                          HttpServletRequest request) {
        log.warn("Content-Type no soportado en {}: {}", request.getRequestURI(), ex.getContentType());
        return construir(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "TIPO_CONTENIDO_NO_SOPORTADO",
                "El Content-Type debe ser application/json", List.of(), request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> manejarMetodo(HttpRequestMethodNotSupportedException ex,
                                                       HttpServletRequest request) {
        log.warn("Método {} no permitido en {}", ex.getMethod(), request.getRequestURI());
        return construir(HttpStatus.METHOD_NOT_ALLOWED, "METODO_NO_PERMITIDO",
                "El método " + ex.getMethod() + " no está permitido en este recurso", List.of(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> manejarNoEncontrado(NoResourceFoundException ex, HttpServletRequest request) {
        log.warn("Recurso no encontrado: {}", request.getRequestURI());
        return construir(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO",
                "El recurso solicitado no existe", List.of(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarInesperado(Exception ex, HttpServletRequest request) {
        log.error("Error inesperado en {}", request.getRequestURI(), ex);
        return construir(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO",
                "Ocurrió un error inesperado. Intenta de nuevo más tarde", List.of(), request);
    }

    private static java.util.Optional<String> campoConError(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
            String campo = jackson.getPath().stream()
                    .map(JacksonException.Reference::getPropertyName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            return campo.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(campo);
        }
        return java.util.Optional.empty();
    }

    private static ResponseEntity<ErrorResponse> construir(HttpStatus status, String codigo, String mensaje,
                                                           List<String> detalles, HttpServletRequest request) {
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), codigo, mensaje, detalles,
                request.getRequestURI(), MDC.get(TraceIdFilter.TRACE_ID));
        return ResponseEntity.status(status).body(body);
    }
}
