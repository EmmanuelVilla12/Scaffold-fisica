package co.com.crediya.api.usuario;

import co.com.crediya.api.usuario.dto.RegistrarUsuarioRequest;
import co.com.crediya.api.usuario.dto.UsuarioResponse;
import co.com.crediya.model.usuario.Usuario;
import co.com.crediya.usecase.consultarusuarios.ConsultarUsuariosUseCase;
import co.com.crediya.usecase.registrarusuario.RegistrarUsuarioUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@Slf4j
@RestController
@RequestMapping(value = "/api/v1/usuarios", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class UsuarioController {

    private final RegistrarUsuarioUseCase registrarUsuarioUseCase;
    private final ConsultarUsuariosUseCase consultarUsuariosUseCase;

    @GetMapping
    public List<UsuarioResponse> listar() {
        log.info("GET /api/v1/usuarios - consulta de usuarios");
        return consultarUsuariosUseCase.listar().stream()
                .map(UsuarioResponse::fromDomain)
                .toList();
    }

    @GetMapping("/{idUsuario}")
    public UsuarioResponse obtenerPorId(@PathVariable("idUsuario") Long idUsuario) {
        log.info("GET /api/v1/usuarios/{} - consulta de usuario", idUsuario);
        return UsuarioResponse.fromDomain(consultarUsuariosUseCase.obtenerPorId(idUsuario));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioResponse> registrar(@RequestBody RegistrarUsuarioRequest request) {
        log.info("POST /api/v1/usuarios - solicitud de registro recibida");

        Usuario registrado = registrarUsuarioUseCase.registrar(request.toDomain());

        log.info("POST /api/v1/usuarios - usuario creado con id {}", registrado.getIdUsuario());
        return ResponseEntity
                .created(URI.create("/api/v1/usuarios/" + registrado.getIdUsuario()))
                .body(UsuarioResponse.fromDomain(registrado));
    }
}
