package co.com.crediya.api.usuario.dto;

import co.com.crediya.model.usuario.Usuario;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cuerpo del POST /api/v1/usuarios. Las reglas de negocio se validan en el caso de uso.
 */
public record RegistrarUsuarioRequest(
        String nombre,
        String apellido,
        String email,
        String documentoIdentidad,
        String telefono,
        LocalDate fechaNacimiento,
        String direccion,
        Long idRol,
        BigDecimal salarioBase
) {
    public Usuario toDomain() {
        return Usuario.builder()
                .nombre(nombre)
                .apellido(apellido)
                .email(email)
                .documentoIdentidad(documentoIdentidad)
                .telefono(telefono)
                .fechaNacimiento(fechaNacimiento)
                .direccion(direccion)
                .idRol(idRol)
                .salarioBase(salarioBase)
                .build();
    }
}
