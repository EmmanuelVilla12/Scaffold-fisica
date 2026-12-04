package co.com.crediya.model.exceptions;

/**
 * Tipos de error de negocio. La capa de entrada decide el código HTTP de cada uno.
 */
public enum TipoError {
    DATOS_INVALIDOS,
    CORREO_YA_REGISTRADO,
    ROL_NO_ENCONTRADO,
    USUARIO_NO_ENCONTRADO
}
