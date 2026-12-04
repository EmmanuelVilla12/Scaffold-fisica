package co.com.crediya.usecase.registrarusuario;

import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.TipoError;
import co.com.crediya.model.rol.Rol;
import co.com.crediya.model.rol.gateways.RolRepository;
import co.com.crediya.model.usuario.Usuario;
import co.com.crediya.model.usuario.gateways.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrarUsuarioUseCaseTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private RolRepository rolRepository;

    private RegistrarUsuarioUseCase useCase;

    private final Rol cliente = Rol.builder().idRol(3L).nombre("CLIENTE").build();

    @BeforeEach
    void setUp() {
        useCase = new RegistrarUsuarioUseCase(usuarioRepository, rolRepository);
    }

    private Usuario.UsuarioBuilder valido() {
        return Usuario.builder()
                .nombre("Ana")
                .apellido("Pérez")
                .email("ana.perez@correo.com")
                .telefono("+57 3001234567")
                .fechaNacimiento(LocalDate.of(1995, 5, 20))
                .direccion("Calle 10 # 20-30")
                .salarioBase(new BigDecimal("3500000"));
    }

    @Test
    void registraUsuarioConRolPorDefectoYDatosNormalizados() {
        when(usuarioRepository.existsByEmail("ana.perez@correo.com")).thenReturn(false);
        when(rolRepository.findByNombre("CLIENTE")).thenReturn(Optional.of(cliente));
        when(usuarioRepository.save(any())).thenAnswer(inv -> ((Usuario) inv.getArgument(0)).toBuilder().idUsuario(1L).build());

        Usuario resultado = useCase.registrar(valido()
                .nombre("  Ana  ")
                .email(" Ana.Perez@Correo.com ")
                .documentoIdentidad("   ")
                .build());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertEquals("Ana", guardado.getNombre());
        assertEquals("ana.perez@correo.com", guardado.getEmail());
        assertNull(guardado.getDocumentoIdentidad());
        assertEquals(3L, guardado.getIdRol());
        assertEquals(1L, resultado.getIdUsuario());
    }

    @Test
    void usaElRolIndicadoSiExiste() {
        Rol asesor = Rol.builder().idRol(2L).nombre("ASESOR").build();
        when(usuarioRepository.existsByEmail(any())).thenReturn(false);
        when(rolRepository.findById(2L)).thenReturn(Optional.of(asesor));
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Usuario resultado = useCase.registrar(valido().idRol(2L).build());

        assertEquals(2L, resultado.getIdRol());
    }

    @Test
    void rechazaCamposObligatoriosVacios() {
        Usuario usuario = Usuario.builder().nombre(" ").apellido("").email(null).salarioBase(null).build();

        BusinessException ex = assertThrows(BusinessException.class, () -> useCase.registrar(usuario));

        assertEquals(TipoError.DATOS_INVALIDOS, ex.getTipo());
        assertEquals(4, ex.getDetalles().size());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rechazaEmailConFormatoInvalido() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> useCase.registrar(valido().email("ana-correo.com").build()));

        assertEquals(TipoError.DATOS_INVALIDOS, ex.getTipo());
        assertTrue(ex.getDetalles().getFirst().contains("email"));
    }

    @Test
    void rechazaSalarioFueraDeRango() {
        BusinessException mayor = assertThrows(BusinessException.class,
                () -> useCase.registrar(valido().salarioBase(new BigDecimal("15000000.01")).build()));
        BusinessException negativo = assertThrows(BusinessException.class,
                () -> useCase.registrar(valido().salarioBase(new BigDecimal("-1")).build()));

        assertTrue(mayor.getDetalles().getFirst().contains("salarioBase"));
        assertTrue(negativo.getDetalles().getFirst().contains("salarioBase"));
    }

    @Test
    void aceptaLosLimitesDelSalario() {
        when(usuarioRepository.existsByEmail(any())).thenReturn(false);
        when(rolRepository.findByNombre("CLIENTE")).thenReturn(Optional.of(cliente));
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        useCase.registrar(valido().salarioBase(BigDecimal.ZERO).build());
        useCase.registrar(valido().salarioBase(new BigDecimal("15000000")).build());

        verify(usuarioRepository, org.mockito.Mockito.times(2)).save(any());
    }

    @Test
    void rechazaFechaDeNacimientoFutura() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> useCase.registrar(valido().fechaNacimiento(LocalDate.now().plusDays(1)).build()));

        assertTrue(ex.getDetalles().getFirst().contains("fechaNacimiento"));
    }

    @Test
    void rechazaCorreoYaRegistrado() {
        when(usuarioRepository.existsByEmail("ana.perez@correo.com")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> useCase.registrar(valido().build()));

        assertEquals(TipoError.CORREO_YA_REGISTRADO, ex.getTipo());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rechazaRolInexistente() {
        when(usuarioRepository.existsByEmail(any())).thenReturn(false);
        when(rolRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> useCase.registrar(valido().idRol(99L).build()));

        assertEquals(TipoError.ROL_NO_ENCONTRADO, ex.getTipo());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rechazaSolicitudNula() {
        BusinessException ex = assertThrows(BusinessException.class, () -> useCase.registrar(null));

        assertEquals(TipoError.DATOS_INVALIDOS, ex.getTipo());
    }

    @Test
    void enmascaraElCorreoEnLosLogs() {
        assertEquals("a***@correo.com", RegistrarUsuarioUseCase.enmascarar("ana@correo.com"));
        assertEquals("***", RegistrarUsuarioUseCase.enmascarar(null));
    }
}
