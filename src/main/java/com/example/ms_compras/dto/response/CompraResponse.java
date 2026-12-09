package com.example.ms_compras.dto.response;

import com.example.ms_compras.model.EstadoCompra;

import java.math.BigDecimal;
import java.time.Instant;

public record CompraResponse(
        Long id,
        Long idUsuario,
        VideojuegoResumen videojuego,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal montoTotal,
        EstadoCompra estado,
        Instant fechaCompra,
        Instant fechaProcesada) {
}
