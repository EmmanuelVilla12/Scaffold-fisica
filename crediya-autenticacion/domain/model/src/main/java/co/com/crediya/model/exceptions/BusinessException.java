package co.com.crediya.model.exceptions;

import lombok.Getter;

import java.util.List;

/**
 * Excepción de negocio con un tipo y, opcionalmente, el detalle de cada validación fallida.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final TipoError tipo;
    private final List<String> detalles;

    public BusinessException(TipoError tipo, String mensaje) {
        this(tipo, mensaje, List.of());
    }

    public BusinessException(TipoError tipo, String mensaje, List<String> detalles) {
        super(mensaje);
        this.tipo = tipo;
        this.detalles = detalles == null ? List.of() : List.copyOf(detalles);
    }
}
