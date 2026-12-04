package co.com.crediya.jpa.usuario;

import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.TipoError;
import co.com.crediya.model.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioRepositoryAdapterTest {

    @Mock
    private UsuarioDataRepository repository;
    @Mock
    private ObjectMapper mapper;

    private UsuarioRepositoryAdapter adapter;

    private final Usuario usuario = Usuario.builder()
            .nombre("Ana").apellido("Pérez").email("ana@correo.com")
            .fechaNacimiento(LocalDate.of(1995, 5, 20))
            .idRol(3L).salarioBase(new BigDecimal("3500000"))
            .build();

    @BeforeEach
    void setUp() {
        adapter = new UsuarioRepositoryAdapter(repository, mapper);
    }

    @Test
    void guardaYMapeaTodosLosCampos() {
        when(repository.save(any())).thenAnswer(inv -> {
            UsuarioEntity entity = inv.getArgument(0);
            entity.setIdUsuario(10L);
            return entity;
        });

        Usuario guardado = adapter.save(usuario);

        assertEquals(10L, guardado.getIdUsuario());
        assertEquals("ana@correo.com", guardado.getEmail());
        assertEquals(LocalDate.of(1995, 5, 20), guardado.getFechaNacimiento());
        assertEquals(3L, guardado.getIdRol());
        assertEquals(new BigDecimal("3500000"), guardado.getSalarioBase());
    }

    @Test
    void traduceLaViolacionDeCorreoUnico() {
        when(repository.save(any())).thenThrow(new DataIntegrityViolationException("dup",
                new SQLException("duplicate key value violates unique constraint \"uk_usuario_email\"")));

        BusinessException ex = assertThrows(BusinessException.class, () -> adapter.save(usuario));

        assertEquals(TipoError.CORREO_YA_REGISTRADO, ex.getTipo());
    }

    @Test
    void propagaOtrasViolacionesDeIntegridad() {
        DataIntegrityViolationException error = new DataIntegrityViolationException("fk",
                new SQLException("violates foreign key constraint \"fk_usuario_rol\""));
        when(repository.save(any())).thenThrow(error);

        assertSame(error, assertThrows(DataIntegrityViolationException.class, () -> adapter.save(usuario)));
    }

    @Test
    void consultaSiExisteElCorreo() {
        when(repository.existsByEmailIgnoreCase("ana@correo.com")).thenReturn(true);

        assertTrue(adapter.existsByEmail("ana@correo.com"));
    }

    @Test
    void buscaPorId() {
        when(repository.findById(10L)).thenReturn(Optional.of(UsuarioEntity.fromDomain(usuario)));

        assertEquals("Ana", adapter.findById(10L).getNombre());
    }
}
