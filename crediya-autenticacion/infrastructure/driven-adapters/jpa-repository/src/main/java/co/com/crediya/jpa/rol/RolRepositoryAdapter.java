package co.com.crediya.jpa.rol;

import co.com.crediya.model.rol.Rol;
import co.com.crediya.model.rol.gateways.RolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class RolRepositoryAdapter implements RolRepository {

    private final RolDataRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Rol> findById(Long idRol) {
        return repository.findById(idRol).map(RolEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Rol> findByNombre(String nombre) {
        return repository.findByNombreIgnoreCase(nombre).map(RolEntity::toDomain);
    }
}
