package com.example.ms_compras;

import com.example.ms_compras.client.UsuarioClient;
import com.example.ms_compras.dto.response.UsuarioResumen;
import com.example.ms_compras.exception.RecursoNoEncontradoException;
import com.example.ms_compras.messaging.CompraCreadaEvent;
import com.example.ms_compras.messaging.CompraEventPublisher;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de integracion de la API de compras y del catalogo (H2, ms-usuarios y SQS simulados).
 * El CatalogoSeeder carga 5 videojuegos (ids 1 a 5) con stock 500 al iniciar el contexto.
 */
@SpringBootTest
class MsComprasApplicationTests {

    private static final String SECRET = "test-secret-de-al-menos-32-caracteres-123456";

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private UsuarioClient usuarioClient;

    @MockitoBean
    private CompraEventPublisher publisher;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(usuarioClient.obtenerUsuario(anyLong()))
                .thenAnswer(i -> new UsuarioResumen(i.getArgument(0), "Test", "user" + i.getArgument(0) + "@test.cl"));
    }

    // ---------------------------------------------------------------- Compras

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/compras")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/videojuegos")).andExpect(status().isUnauthorized());
    }

    @Test
    void crearCompraCalculaElTotalConElPrecioDelCatalogoYPublicaEvento() throws Exception {
        // videojuego 5 = Hollow Knight, precio 9990
        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":5,\"cantidad\":2}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/compras/")))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.videojuego.titulo").value("Hollow Knight"))
                .andExpect(jsonPath("$.cantidad").value(2))
                .andExpect(jsonPath("$.precioUnitario").value(9990.0))
                .andExpect(jsonPath("$.montoTotal").value(19980.0));

        ArgumentCaptor<CompraCreadaEvent> evento = ArgumentCaptor.forClass(CompraCreadaEvent.class);
        verify(publisher).publicar(evento.capture());
        assertThat(evento.getValue().idVideojuego()).isEqualTo(5L);
        assertThat(evento.getValue().montoTotal()).isEqualByComparingTo("19980");
    }

    @Test
    void compraDescuentaStockDelVideojuego() throws Exception {
        String admin = token(1L, "ADMIN");
        int antes = stock(4L, admin);
        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(8L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":4,\"cantidad\":3}"))
                .andExpect(status().isCreated());
        assertThat(stock(4L, admin)).isEqualTo(antes - 3);
    }

    @Test
    void stockInsuficienteDevuelve409() throws Exception {
        String admin = token(1L, "ADMIN");
        String id = crearVideojuego(admin, "Juego Escaso", "PC", "1000", 1);

        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(9L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":" + id + ",\"cantidad\":2}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("Stock insuficiente")));
    }

    @Test
    void datosInvalidosDevuelven400ConDetalle() throws Exception {
        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":null,\"cantidad\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.idVideojuego").exists())
                .andExpect(jsonPath("$.errores.cantidad").exists());
    }

    @Test
    void videojuegoInexistenteDevuelve404() throws Exception {
        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":99999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"));
    }

    @Test
    void compraDeUsuarioInexistenteDevuelve404() throws Exception {
        when(usuarioClient.obtenerUsuario(99L)).thenThrow(new RecursoNoEncontradoException("Usuario", 99L));

        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idUsuario\":99,\"idVideojuego\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void usuarioNoPuedeComprarANombreDeOtro() throws Exception {
        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idUsuario\":8,\"idVideojuego\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listadoPaginadoYUsuarioSoloVeLoSuyo() throws Exception {
        crearCompra(21L, 1);
        crearCompra(22L, 1);

        mvc.perform(get("/api/compras?size=10").header("Authorization", "Bearer " + token(21L, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].idUsuario").value(everyItem(is(21))))
                .andExpect(jsonPath("$.page.size").value(10));
    }

    @Test
    void flujoDeEstadoSoloServiceOAdmin() throws Exception {
        String id = crearCompra(5L, 2);

        mvc.perform(patch("/api/compras/" + id + "/estado")
                        .header("Authorization", "Bearer " + token(5L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"PROCESADA\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/compras/" + id + "/estado")
                        .header("Authorization", "Bearer " + token(null, "SERVICE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"PROCESADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PROCESADA"))
                .andExpect(jsonPath("$.fechaProcesada").exists());

        mvc.perform(patch("/api/compras/" + id + "/estado")
                        .header("Authorization", "Bearer " + token(null, "SERVICE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"RECHAZADA\"}"))
                .andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------- Videojuegos (CRUD)

    @Test
    void crudCompletoDeVideojuegos() throws Exception {
        String admin = token(1L, "ADMIN");

        // CREATE
        String id = crearVideojuego(admin, "Celeste", "PC", "7990", 50);

        // READ
        mvc.perform(get("/api/videojuegos/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Celeste"));

        // UPDATE
        mvc.perform(put("/api/videojuegos/" + id).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Celeste\",\"plataforma\":\"PC\",\"precio\":5990,\"stock\":40}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precio").value(5990.0))
                .andExpect(jsonPath("$.stock").value(40));

        // DELETE
        mvc.perform(delete("/api/videojuegos/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/videojuegos/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void listarCatalogoFiltradoPorPlataforma() throws Exception {
        mvc.perform(get("/api/videojuegos?plataforma=ps5").header("Authorization", "Bearer " + token(7L, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].plataforma").value(everyItem(is("PS5"))));
    }

    @Test
    void usuarioNoPuedeModificarElCatalogo() throws Exception {
        mvc.perform(post("/api/videojuegos").header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"X\",\"plataforma\":\"PC\",\"precio\":1000,\"stock\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void videojuegoDuplicadoDevuelve409YConCompraNoSePuedeEliminar() throws Exception {
        String admin = token(1L, "ADMIN");
        mvc.perform(post("/api/videojuegos").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Halo Infinite\",\"plataforma\":\"Xbox\",\"precio\":1000,\"stock\":1}"))
                .andExpect(status().isConflict());

        String id = crearVideojuego(admin, "Hades", "Switch", "19990", 10);
        crearCompra(30L, Integer.parseInt(id));
        mvc.perform(delete("/api/videojuegos/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isConflict());
    }

    @Test
    void comprasDeUnVideojuegoRecorrenLaRelacion() throws Exception {
        String admin = token(1L, "ADMIN");
        String id = crearVideojuego(admin, "Stardew Valley", "PC", "8990", 20);
        crearCompra(40L, Integer.parseInt(id));
        crearCompra(41L, Integer.parseInt(id));

        mvc.perform(get("/api/videojuegos/" + id + "/compras").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].videojuego.titulo").value(everyItem(is("Stardew Valley"))));
    }

    // ---------------------------------------------------------------- utilidades

    private String crearCompra(Long uid, int idVideojuego) throws Exception {
        String body = mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(uid, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":" + idVideojuego + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return body.replaceAll("(?s)^.*?\"id\"\\s*:\\s*(\\d+).*$", "$1");
    }

    private String crearVideojuego(String admin, String titulo, String plataforma, String precio, int stock) throws Exception {
        String body = mvc.perform(post("/api/videojuegos").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"plataforma\":\"" + plataforma
                                + "\",\"precio\":" + precio + ",\"stock\":" + stock + "}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/videojuegos/")))
                .andReturn().getResponse().getContentAsString();
        return body.replaceAll("(?s)^.*?\"id\"\\s*:\\s*(\\d+).*$", "$1");
    }

    private int stock(Long idVideojuego, String admin) throws Exception {
        String body = mvc.perform(get("/api/videojuegos/" + idVideojuego).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Integer.parseInt(body.replaceAll(".*\"stock\"\\s*:\\s*(\\d+).*", "$1"));
    }

    /** JWT igual al que emite ms-usuarios (o la Lambda con rol SERVICE). */
    private static String token(Long uid, String rol) {
        var key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(key));
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject(uid == null ? "lambda-procesar-compras" : "user" + uid + "@test.cl")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("roles", List.of(rol));
        if (uid != null) {
            claims.claim("uid", uid);
        }
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
                .getTokenValue();
    }
}
