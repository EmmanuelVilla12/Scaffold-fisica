package co.com.crediya.usecase.consultarusuarios;

import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.TipoError;
import co.com.crediya.model.usuario.Usuario;
import co.com.crediya.model.usuario.gateways.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarUsuariosUseCaseTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private ConsultarUsuariosUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ConsultarUsuariosUseCase(usuarioRepository);
    }

    @Test
    void listaOrdenadoPorId() {
        when(usuarioRepository.findAll()).thenReturn(List.of(
                Usuario.builder().idUsuario(3L).build(),
                Usuario.builder().idUsuario(1L).build(),
                Usuario.builder().idUsuario(2L).build()));

        List<Usuario> usuarios = useCase.listar();

        assertEquals(List.of(1L, 2L, 3L), usuarios.stream().map(Usuario::getIdUsuario).toList());
    }

    @Test
    void listaVacia() {
        when(usuarioRepository.findAll()).thenReturn(List.of());

        assertTrue(useCase.listar().isEmpty());
    }

    @Test
    void obtienePorId() {
        when(usuarioRepository.findById(1L)).thenReturn(Usuario.builder().idUsuario(1L).nombre("Ana").build());

        assertEquals("Ana", useCase.obtenerPorId(1L).getNombre());
    }

    @Test
    void lanzaNoEncontradoSiNoExiste() {
        when(usuarioRepository.findById(9L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> useCase.obtenerPorId(9L));

        assertEquals(TipoError.USUARIO_NO_ENCONTRADO, ex.getTipo());
    }

    @Test
    void rechazaIdInvalido() {
        assertEquals(TipoError.DATOS_INVALIDOS,
                assertThrows(BusinessException.class, () -> useCase.obtenerPorId(0L)).getTipo());
        assertEquals(TipoError.DATOS_INVALIDOS,
                assertThrows(BusinessException.class, () -> useCase.obtenerPorId(null)).getTipo());
        verifyNoInteractions(usuarioRepository);
    }
}
