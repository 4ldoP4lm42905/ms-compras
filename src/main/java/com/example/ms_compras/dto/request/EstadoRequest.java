package com.example.ms_compras.dto.request;

import com.example.ms_compras.model.EstadoCompra;
import jakarta.validation.constraints.NotNull;

public record EstadoRequest(@NotNull(message = "es obligatorio") EstadoCompra estado) {
}
