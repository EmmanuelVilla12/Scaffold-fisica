package co.com.crediya.jpa.usuario;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

public interface UsuarioDataRepository extends CrudRepository<UsuarioEntity, Long>,
        QueryByExampleExecutor<UsuarioEntity> {

    boolean existsByEmailIgnoreCase(String email);
}
