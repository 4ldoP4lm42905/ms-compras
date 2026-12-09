package com.example.ms_compras.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Solicitud de compra. El precio y el total NO los envia el cliente: se calculan desde el catalogo.
 * idUsuario es opcional: si no viene se usa el del JWT (solo un ADMIN puede comprar a nombre de otro).
 * cantidad es opcional: por defecto 1.
 */
public record CompraRequest(
        @Positive(message = "debe ser positivo") Long idUsuario,
        @NotNull(message = "es obligatorio") @Positive(message = "debe ser positivo") Long idVideojuego,
        @Min(value = 1, message = "debe ser al menos 1") @Max(value = 10, message = "maximo 10 unidades por compra")
        Integer cantidad) {

    public int cantidadOPorDefecto() {
        return cantidad == null ? 1 : cantidad;
    }
}
