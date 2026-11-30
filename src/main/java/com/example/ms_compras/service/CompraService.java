package com.example.ms_compras.service;

import com.example.ms_compras.dto.request.CompraRequest;
import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.model.EstadoCompra;
import com.example.ms_compras.security.UsuarioAutenticado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CompraService {

    /** ADMIN filtra por cualquier usuario; un USER siempre ve solo las suyas. */
    Page<CompraResponse> listar(UsuarioAutenticado solicitante, Long idUsuario, EstadoCompra estado, Pageable pageable);

    CompraResponse obtener(Long id, UsuarioAutenticado solicitante);

    CompraResponse crear(CompraRequest request, UsuarioAutenticado solicitante);

    CompraResponse actualizarEstado(Long id, EstadoCompra estado);
}
