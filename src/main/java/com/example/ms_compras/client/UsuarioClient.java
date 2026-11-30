package com.example.ms_compras.client;

import com.example.ms_compras.dto.response.UsuarioResumen;
import com.example.ms_compras.exception.RecursoNoEncontradoException;
import com.example.ms_compras.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Comunicacion sincrona ms-compras -> ms-usuarios.
 * Propaga el JWT de la peticion original: ms-usuarios vuelve a validarlo (zero trust).
 */
@Component
public class UsuarioClient {

    private final RestClient restClient;

    public UsuarioClient(@Qualifier("usuariosRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public UsuarioResumen obtenerUsuario(Long id) {
        try {
            return restClient.get()
                    .uri("/api/usuarios/{id}", id)
                    .headers(this::propagarToken)
                    .retrieve()
                    .body(UsuarioResumen.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RecursoNoEncontradoException("Usuario", id);
        } catch (HttpClientErrorException.Forbidden e) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes operar sobre el usuario " + id);
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("ms-usuarios no disponible: " + e.getMessage());
        }
    }

    private void propagarToken(HttpHeaders headers) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            headers.setBearerAuth(jwt.getToken().getTokenValue());
        }
    }
}
