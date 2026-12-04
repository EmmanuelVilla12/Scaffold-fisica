package co.com.crediya.jpa.usuario;

import co.com.crediya.jpa.helper.AdapterOperations;
import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.TipoError;
import co.com.crediya.model.usuario.Usuario;
import co.com.crediya.model.usuario.gateways.UsuarioRepository;
import lombok.extern.slf4j.Slf4j;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Slf4j
@Repository
public class UsuarioRepositoryAdapter
        extends AdapterOperations<Usuario, UsuarioEntity, Long, UsuarioDataRepository>
        implements UsuarioRepository {

    static final String RESTRICCION_EMAIL_UNICO = "uk_usuario_email";

    public UsuarioRepositoryAdapter(UsuarioDataRepository repository, ObjectMapper mapper) {
        super(repository, mapper, UsuarioEntity::toDomain);
    }

    @Override
    protected UsuarioEntity toData(Usuario usuario) {
        return UsuarioEntity.fromDomain(usuario);
    }

    /**
     * Guardado atómico: si algo falla, la transacción se revierte completa.
     */
    @Override
    @Transactional
    public Usuario save(Usuario usuario) {
        try {
            Usuario guardado = super.save(usuario);
            log.debug("Usuario persistido en base de datos con id {}", guardado.getIdUsuario());
            return guardado;
        } catch (DataIntegrityViolationException e) {
            // Dos registros simultáneos con el mismo correo: lo frena la restricción única de la tabla
            if (violaEmailUnico(e)) {
                log.warn("Restricción {} violada al guardar usuario", RESTRICCION_EMAIL_UNICO);
                throw new BusinessException(TipoError.CORREO_YA_REGISTRADO,
                        "El correo electrónico ya se encuentra registrado");
            }
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return repository.existsByEmailIgnoreCase(email);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> findAll() {
        return super.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Usuario findById(Long idUsuario) {
        return super.findById(idUsuario);
    }

    private static boolean violaEmailUnico(DataIntegrityViolationException e) {
        String mensaje = e.getMostSpecificCause().getMessage();
        return mensaje != null && mensaje.toLowerCase(Locale.ROOT).contains(RESTRICCION_EMAIL_UNICO);
    }
}
