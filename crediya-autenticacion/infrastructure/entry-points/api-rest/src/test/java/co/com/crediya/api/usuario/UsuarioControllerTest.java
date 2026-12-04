package co.com.crediya.api.usuario;

import co.com.crediya.api.TestConfig;
import co.com.crediya.api.config.TraceIdFilter;
import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.TipoError;
import co.com.crediya.model.usuario.Usuario;
import co.com.crediya.usecase.consultarusuarios.ConsultarUsuariosUseCase;
import co.com.crediya.usecase.registrarusuario.RegistrarUsuarioUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = TestConfig.class)
class UsuarioControllerTest {

    private static final String URL = "/api/v1/usuarios";
    private static final String BODY_VALIDO = """
            {"nombre":"Ana","apellido":"Pérez","email":"ana@correo.com","telefono":"3001234567",
             "fechaNacimiento":"1995-05-20","direccion":"Calle 10","salarioBase":3500000}
            """;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TraceIdFilter traceIdFilter;

    @MockitoBean
    private RegistrarUsuarioUseCase useCase;

    @MockitoBean
    private ConsultarUsuariosUseCase consultarUseCase;

    private RestTestClient client;

    @BeforeEach
    void setup() {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(traceIdFilter).build();
        client = RestTestClient.bindTo(mockMvc).build();
    }

    private RestTestClient.ResponseSpec post(String body) {
        return client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    @Test
    void registraUsuarioYDevuelve201() {
        when(useCase.registrar(any())).thenAnswer(inv ->
                ((Usuario) inv.getArgument(0)).toBuilder().idUsuario(7L).idRol(3L).build());

        post(BODY_VALIDO)
                .expectStatus().isCreated()
                .expectHeader().valueEquals("Location", URL + "/7")
                .expectHeader().exists("X-Trace-Id")
                .expectBody()
                .jsonPath("$.idUsuario").isEqualTo(7)
                .jsonPath("$.email").isEqualTo("ana@correo.com")
                .jsonPath("$.fechaNacimiento").isEqualTo("1995-05-20")
                .jsonPath("$.idRol").isEqualTo(3);
    }

    @Test
    void devuelve400ConDetallesCuandoFallanLasValidaciones() {
        when(useCase.registrar(any())).thenThrow(new BusinessException(TipoError.DATOS_INVALIDOS,
                "Los datos del usuario no son válidos", List.of("El campo nombre es obligatorio")));

        post("{}")
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS")
                .jsonPath("$.detalles[0]").isEqualTo("El campo nombre es obligatorio")
                .jsonPath("$.traceId").exists();
    }

    @Test
    void devuelve409CuandoElCorreoYaExiste() {
        when(useCase.registrar(any())).thenThrow(new BusinessException(TipoError.CORREO_YA_REGISTRADO,
                "El correo electrónico ya se encuentra registrado"));

        post(BODY_VALIDO)
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("CORREO_YA_REGISTRADO");
    }

    @Test
    void devuelve400CuandoElSalarioNoEsNumerico() {
        post("""
                {"nombre":"Ana","apellido":"Pérez","email":"ana@correo.com","salarioBase":"mucho"}
                """)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS")
                .jsonPath("$.detalles[0]").isEqualTo("El campo salarioBase tiene un formato o tipo de dato inválido");

        verify(useCase, never()).registrar(any());
    }

    @Test
    void devuelve400CuandoElJsonEstaMalFormado() {
        post("{\"nombre\": ")
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.detalles[0]").isEqualTo("El JSON enviado está mal formado");
    }

    @Test
    void devuelve415SiNoEsJson() {
        client.post().uri(URL)
                .contentType(MediaType.TEXT_PLAIN)
                .body("hola")
                .exchange()
                .expectStatus().isEqualTo(415)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("TIPO_CONTENIDO_NO_SOPORTADO");
    }

    @Test
    void ocultaLosErroresInesperados() {
        when(useCase.registrar(any())).thenThrow(new IllegalStateException("conexión rechazada a la BD"));

        post(BODY_VALIDO)
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("ERROR_INTERNO")
                .jsonPath("$.mensaje").isEqualTo("Ocurrió un error inesperado. Intenta de nuevo más tarde");
    }

    @Test
    void listaLosUsuarios() {
        when(consultarUseCase.listar()).thenReturn(List.of(
                Usuario.builder().idUsuario(1L).nombre("Ana").email("ana@correo.com").build(),
                Usuario.builder().idUsuario(2L).nombre("Luis").email("luis@correo.com").build()));

        client.get().uri(URL).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].nombre").isEqualTo("Ana")
                .jsonPath("$[1].email").isEqualTo("luis@correo.com");
    }

    @Test
    void listaVaciaDevuelve200() {
        when(consultarUseCase.listar()).thenReturn(List.of());

        client.get().uri(URL).exchange()
                .expectStatus().isOk()
                .expectBody().json("[]");
    }

    @Test
    void obtieneUsuarioPorId() {
        when(consultarUseCase.obtenerPorId(1L)).thenReturn(Usuario.builder().idUsuario(1L).nombre("Ana").build());

        client.get().uri(URL + "/1").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.nombre").isEqualTo("Ana");
    }

    @Test
    void devuelve404SiElUsuarioNoExiste() {
        when(consultarUseCase.obtenerPorId(50L)).thenThrow(new BusinessException(TipoError.USUARIO_NO_ENCONTRADO,
                "No existe un usuario con id 50"));

        client.get().uri(URL + "/50").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.codigo").isEqualTo("USUARIO_NO_ENCONTRADO");
    }

    @Test
    void devuelve400SiElIdNoEsNumerico() {
        client.get().uri(URL + "/abc").exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.detalles[0]").isEqualTo("El parámetro idUsuario debe ser numérico");
    }

    @Test
    void sigueElTraceIdRecibido() {
        when(useCase.registrar(any())).thenReturn(Usuario.builder().idUsuario(1L).salarioBase(BigDecimal.ONE).build());

        client.post().uri(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Trace-Id", "abc-123")
                .body(BODY_VALIDO)
                .exchange()
                .expectHeader().valueEquals("X-Trace-Id", "abc-123");
    }
}
