package co.com.crediya.model.usuario.gateways;

import co.com.crediya.model.usuario.Usuario;

import java.util.List;

/**
 * Puerto de salida para la persistencia de usuarios.
 */
public interface UsuarioRepository {

    Usuario save(Usuario usuario);

    boolean existsByEmail(String email);

    List<Usuario> findAll();

    /** Devuelve null si no existe. */
    Usuario findById(Long idUsuario);
}
