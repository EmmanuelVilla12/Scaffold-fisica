package co.com.crediya.api.usuario.dto;

import co.com.crediya.model.usuario.Usuario;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UsuarioResponse(
        Long idUsuario,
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
    public static UsuarioResponse fromDomain(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getIdUsuario(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getEmail(),
                usuario.getDocumentoIdentidad(),
                usuario.getTelefono(),
                usuario.getFechaNacimiento(),
                usuario.getDireccion(),
                usuario.getIdRol(),
                usuario.getSalarioBase());
    }
}
