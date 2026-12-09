package com.example.ms_compras.mapper;

import com.example.ms_compras.dto.request.VideojuegoRequest;
import com.example.ms_compras.dto.response.VideojuegoResponse;
import com.example.ms_compras.model.Videojuego;
import org.springframework.stereotype.Component;

@Component
public class VideojuegoMapper {

    public VideojuegoResponse toResponse(Videojuego v) {
        return new VideojuegoResponse(v.getId(), v.getTitulo(), v.getPlataforma(), v.getPrecio(), v.getStock());
    }

    public Videojuego toEntity(VideojuegoRequest r) {
        return new Videojuego(r.titulo().trim(), r.plataforma().trim(), r.precio(), r.stock());
    }
}
