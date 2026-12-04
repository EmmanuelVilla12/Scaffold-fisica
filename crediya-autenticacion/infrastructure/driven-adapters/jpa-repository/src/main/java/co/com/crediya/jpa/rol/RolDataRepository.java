package co.com.crediya.jpa.rol;

import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface RolDataRepository extends CrudRepository<RolEntity, Long> {

    Optional<RolEntity> findByNombreIgnoreCase(String nombre);
}
