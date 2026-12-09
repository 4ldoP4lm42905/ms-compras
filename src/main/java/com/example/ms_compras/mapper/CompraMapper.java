package com.example.ms_compras.mapper;

import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.dto.response.VideojuegoResumen;
import com.example.ms_compras.model.Compra;
import com.example.ms_compras.model.Videojuego;
import org.springframework.stereotype.Component;

@Component
public class CompraMapper {

    public CompraResponse toResponse(Compra c) {
        Videojuego v = c.getVideojuego();
        return new CompraResponse(c.getId(), c.getIdUsuario(),
                new VideojuegoResumen(v.getId(), v.getTitulo(), v.getPlataforma()),
                c.getCantidad(), c.getPrecioUnitario(), c.getMontoTotal(),
                c.getEstado(), c.getFechaCompra(), c.getFechaProcesada());
    }
}
