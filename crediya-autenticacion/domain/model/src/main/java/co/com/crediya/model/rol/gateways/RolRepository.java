package co.com.crediya.model.rol.gateways;

import co.com.crediya.model.rol.Rol;

import java.util.Optional;

/**
 * Puerto de salida para consultar roles.
 */
public interface RolRepository {

    Optional<Rol> findById(Long idRol);

    Optional<Rol> findByNombre(String nombre);
}
