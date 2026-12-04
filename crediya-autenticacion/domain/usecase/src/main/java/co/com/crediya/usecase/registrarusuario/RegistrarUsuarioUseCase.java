package co.com.crediya.usecase.registrarusuario;

import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.TipoError;
import co.com.crediya.model.rol.Rol;
import co.com.crediya.model.rol.gateways.RolRepository;
import co.com.crediya.model.usuario.Usuario;
import co.com.crediya.model.usuario.gateways.UsuarioRepository;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * HU 1 - Registrar usuarios en el sistema.
 */
@RequiredArgsConstructor
public class RegistrarUsuarioUseCase {

    private static final Logger LOG = Logger.getLogger(RegistrarUsuarioUseCase.class.getName());

    static final BigDecimal SALARIO_MINIMO = BigDecimal.ZERO;
    static final BigDecimal SALARIO_MAXIMO = new BigDecimal("15000000");
    static final String ROL_POR_DEFECTO = "CLIENTE";

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9 ]{7,20}$");
    private static final int MAX_NOMBRE = 100;
    private static final int MAX_EMAIL = 150;
    private static final int MAX_DOCUMENTO = 30;
    private static final int MAX_DIRECCION = 255;

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public Usuario registrar(Usuario solicitud) {
        if (solicitud == null) {
            throw new BusinessException(TipoError.DATOS_INVALIDOS, "La información del usuario es obligatoria");
        }
        Usuario usuario = normalizar(solicitud);
        LOG.info(() -> "Iniciando registro de usuario con correo " + enmascarar(usuario.getEmail()));

        validarDatos(usuario);

        if (usuarioRepository.existsByEmail(usuario.getEmail())) {
            LOG.warning(() -> "Registro rechazado: el correo " + enmascarar(usuario.getEmail()) + " ya está registrado");
            throw new BusinessException(TipoError.CORREO_YA_REGISTRADO,
                    "El correo electrónico ya se encuentra registrado");
        }

        Rol rol = resolverRol(usuario.getIdRol());
        Usuario guardado = usuarioRepository.save(usuario.toBuilder()
                .idUsuario(null)
                .idRol(rol.getIdRol())
                .build());

        LOG.info(() -> "Usuario registrado con id " + guardado.getIdUsuario() + " y rol " + rol.getNombre());
        return guardado;
    }

    private void validarDatos(Usuario usuario) {
        List<String> errores = new ArrayList<>();

        validarTextoObligatorio(usuario.getNombre(), "nombre", MAX_NOMBRE, errores);
        validarTextoObligatorio(usuario.getApellido(), "apellido", MAX_NOMBRE, errores);

        String email = usuario.getEmail();
        if (email == null) {
            errores.add("El campo email es obligatorio");
        } else if (email.length() > MAX_EMAIL || !EMAIL.matcher(email).matches()) {
            errores.add("El campo email no tiene un formato válido");
        }

        BigDecimal salario = usuario.getSalarioBase();
        if (salario == null) {
            errores.add("El campo salarioBase es obligatorio");
        } else if (salario.compareTo(SALARIO_MINIMO) < 0 || salario.compareTo(SALARIO_MAXIMO) > 0) {
            errores.add("El campo salarioBase debe estar entre 0 y 15000000");
        }

        if (usuario.getTelefono() != null && !TELEFONO.matcher(usuario.getTelefono()).matches()) {
            errores.add("El campo telefono solo admite números, espacios y un + inicial (7 a 20 caracteres)");
        }
        if (usuario.getFechaNacimiento() != null && usuario.getFechaNacimiento().isAfter(LocalDate.now())) {
            errores.add("El campo fechaNacimiento no puede ser una fecha futura");
        }
        if (usuario.getDocumentoIdentidad() != null && usuario.getDocumentoIdentidad().length() > MAX_DOCUMENTO) {
            errores.add("El campo documentoIdentidad no puede superar " + MAX_DOCUMENTO + " caracteres");
        }
        if (usuario.getDireccion() != null && usuario.getDireccion().length() > MAX_DIRECCION) {
            errores.add("El campo direccion no puede superar " + MAX_DIRECCION + " caracteres");
        }

        if (!errores.isEmpty()) {
            LOG.warning(() -> "Registro rechazado por validaciones: " + errores);
            throw new BusinessException(TipoError.DATOS_INVALIDOS, "Los datos del usuario no son válidos", errores);
        }
    }

    private Rol resolverRol(Long idRol) {
        if (idRol == null) {
            return rolRepository.findByNombre(ROL_POR_DEFECTO)
                    .orElseThrow(() -> new BusinessException(TipoError.ROL_NO_ENCONTRADO,
                            "No existe el rol por defecto " + ROL_POR_DEFECTO));
        }
        return rolRepository.findById(idRol)
                .orElseThrow(() -> new BusinessException(TipoError.ROL_NO_ENCONTRADO,
                        "No existe un rol con id " + idRol));
    }

    private static void validarTextoObligatorio(String valor, String campo, int maximo, List<String> errores) {
        if (valor == null) {
            errores.add("El campo " + campo + " es obligatorio");
        } else if (valor.length() > maximo) {
            errores.add("El campo " + campo + " no puede superar " + maximo + " caracteres");
        }
    }

    private static Usuario normalizar(Usuario usuario) {
        String email = limpiar(usuario.getEmail());
        return usuario.toBuilder()
                .nombre(limpiar(usuario.getNombre()))
                .apellido(limpiar(usuario.getApellido()))
                .email(email == null ? null : email.toLowerCase(Locale.ROOT))
                .documentoIdentidad(limpiar(usuario.getDocumentoIdentidad()))
                .telefono(limpiar(usuario.getTelefono()))
                .direccion(limpiar(usuario.getDireccion()))
                .build();
    }

    /** Recorta espacios y convierte los textos vacíos en null. */
    private static String limpiar(String valor) {
        if (valor == null) {
            return null;
        }
        String recortado = valor.trim();
        return recortado.isEmpty() ? null : recortado;
    }

    /** Evita escribir correos completos en los logs. */
    static String enmascarar(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int arroba = email.indexOf('@');
        return email.charAt(0) + "***" + email.substring(arroba);
    }
}
