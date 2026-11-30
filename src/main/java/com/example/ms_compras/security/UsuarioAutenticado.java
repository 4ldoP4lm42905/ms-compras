package com.example.ms_compras.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

/**
 * Identidad del solicitante extraida del JWT. Se inyecta en los controladores como parametro
 * (ver UsuarioAutenticadoArgumentResolver), asi ninguna capa lee claims "a mano".
 */
public record UsuarioAutenticado(Long id, String email, List<String> roles) {

    public static UsuarioAutenticado desde(Jwt jwt) {
        Object uid = jwt.getClaims().get("uid");
        List<String> roles = jwt.getClaimAsStringList("roles");
        return new UsuarioAutenticado(uid instanceof Number n ? n.longValue() : null,
                jwt.getSubject(), roles == null ? List.of() : roles);
    }

    public boolean esAdmin() {
        return roles.contains("ADMIN");
    }

    public boolean esServicio() {
        return roles.contains("SERVICE");
    }

    /** ADMIN y servicios internos pueden ver compras de cualquier usuario. */
    public boolean puedeVerTodo() {
        return esAdmin() || esServicio();
    }
}
