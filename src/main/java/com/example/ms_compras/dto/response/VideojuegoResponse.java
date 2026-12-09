package com.example.ms_compras.dto.response;

import java.math.BigDecimal;

public record VideojuegoResponse(Long id, String titulo, String plataforma, BigDecimal precio, Integer stock) {
}
