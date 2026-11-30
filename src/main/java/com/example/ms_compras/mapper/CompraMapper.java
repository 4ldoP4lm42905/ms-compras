package com.example.ms_compras.mapper;

import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.model.Compra;
import org.springframework.stereotype.Component;

@Component
public class CompraMapper {

    public CompraResponse toResponse(Compra c) {
        return new CompraResponse(c.getId(), c.getIdUsuario(), c.getIdVideojuego(), c.getMontoTotal(),
                c.getEstado(), c.getFechaCompra(), c.getFechaProcesada());
    }
}
