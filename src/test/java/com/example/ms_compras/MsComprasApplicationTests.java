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
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Pruebas de integracion de la API de compras (H2, ms-usuarios y SQS simulados). */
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
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/compras")).andExpect(status().isUnauthorized());
    }

    @Test
    void crearCompraDevuelve201ConLocationYPublicaEventoTrasElCommit() throws Exception {
        when(usuarioClient.obtenerUsuario(7L)).thenReturn(new UsuarioResumen(7L, "Ana", "ana@test.cl"));

        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":10,\"montoTotal\":19990.50}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/compras/")))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.idUsuario").value(7))
                .andExpect(jsonPath("$.montoTotal").value(19990.50));

        ArgumentCaptor<CompraCreadaEvent> evento = ArgumentCaptor.forClass(CompraCreadaEvent.class);
        verify(publisher).publicar(evento.capture());
        assertThat(evento.getValue().emailUsuario()).isEqualTo("ana@test.cl");
        assertThat(evento.getValue().toJson()).contains("\"montoTotal\":19990.50");
    }

    @Test
    void datosInvalidosDevuelven400ConDetalle() throws Exception {
        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":null,\"montoTotal\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.idVideojuego").exists())
                .andExpect(jsonPath("$.errores.montoTotal").exists());
        verifyNoInteractions(usuarioClient);
    }

    @Test
    void compraDeUsuarioInexistenteDevuelve404() throws Exception {
        when(usuarioClient.obtenerUsuario(99L)).thenThrow(new RecursoNoEncontradoException("Usuario", 99L));

        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idUsuario\":99,\"idVideojuego\":10,\"montoTotal\":100}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"));
    }

    @Test
    void usuarioNoPuedeComprarANombreDeOtro() throws Exception {
        mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idUsuario\":8,\"idVideojuego\":10,\"montoTotal\":100}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listadoPaginadoYUsuarioSoloVeLoSuyo() throws Exception {
        when(usuarioClient.obtenerUsuario(anyLong())).thenAnswer(i -> new UsuarioResumen(i.getArgument(0), "x", "x@x.cl"));
        crear(21L);
        crear(22L);

        mvc.perform(get("/api/compras?size=10").header("Authorization", "Bearer " + token(21L, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].idUsuario").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is(21))))
                .andExpect(jsonPath("$.page.size").value(10));
    }

    @Test
    void flujoDeEstadoSoloServiceOAdmin() throws Exception {
        when(usuarioClient.obtenerUsuario(5L)).thenReturn(new UsuarioResumen(5L, "Luis", "luis@test.cl"));
        String id = crear(5L);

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

        // Una compra ya procesada no puede pasar a RECHAZADA
        mvc.perform(patch("/api/compras/" + id + "/estado")
                        .header("Authorization", "Bearer " + token(null, "SERVICE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"RECHAZADA\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void compraInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/compras/987654").header("Authorization", "Bearer " + token(1L, "ADMIN")))
                .andExpect(status().isNotFound());
    }

    private String crear(Long uid) throws Exception {
        String body = mvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token(uid, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVideojuego\":3,\"montoTotal\":5000}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return body.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");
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
