package co.com.crediya.api.error;

import java.time.Instant;
import java.util.List;

/**
 * Formato único de error que recibe quien consume la API.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String codigo,
        String mensaje,
        List<String> detalles,
        String path,
        String traceId
) {
}
