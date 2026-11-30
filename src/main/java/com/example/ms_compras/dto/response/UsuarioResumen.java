package com.example.ms_compras.dto.response;

/** Datos que ms-compras recibe de ms-usuarios (GET /api/usuarios/{id}). */
public record UsuarioResumen(Long id, String nombre, String email) {
}
