package com.example.ms_compras.service;

import com.example.ms_compras.dto.request.VideojuegoRequest;
import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.dto.response.VideojuegoResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Casos de uso del catalogo de videojuegos. */
public interface VideojuegoService {

    Page<VideojuegoResponse> listar(String plataforma, Pageable pageable);

    VideojuegoResponse obtener(Long id);

    VideojuegoResponse crear(VideojuegoRequest request);

    VideojuegoResponse actualizar(Long id, VideojuegoRequest request);

    void eliminar(Long id);

    /** Compras asociadas a un videojuego (navega la relacion 1 ── N). */
    Page<CompraResponse> compras(Long id, Pageable pageable);
}
