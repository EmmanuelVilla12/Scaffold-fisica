package co.com.crediya.usecase.consultarusuarios;

import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.TipoError;
import co.com.crediya.model.usuario.Usuario;
import co.com.crediya.model.usuario.gateways.UsuarioRepository;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

/**
 * Consulta de los usuarios registrados.
 */
@RequiredArgsConstructor
public class ConsultarUsuariosUseCase {

    private static final Logger LOG = Logger.getLogger(ConsultarUsuariosUseCase.class.getName());

    private final UsuarioRepository usuarioRepository;

    public List<Usuario> listar() {
        List<Usuario> usuarios = usuarioRepository.findAll().stream()
                .sorted(Comparator.comparing(Usuario::getIdUsuario,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        LOG.info(() -> "Consulta de usuarios: " + usuarios.size() + " encontrados");
        return usuarios;
    }

    public Usuario obtenerPorId(Long idUsuario) {
        if (idUsuario == null || idUsuario <= 0) {
            throw new BusinessException(TipoError.DATOS_INVALIDOS, "El id del usuario debe ser un número positivo");
        }
        Usuario usuario = usuarioRepository.findById(idUsuario);
        if (usuario == null) {
            LOG.warning(() -> "Usuario con id " + idUsuario + " no encontrado");
            throw new BusinessException(TipoError.USUARIO_NO_ENCONTRADO, "No existe un usuario con id " + idUsuario);
        }
        return usuario;
    }
}
