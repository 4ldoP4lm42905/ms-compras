package com.example.ms_compras.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Solicitud de compra. idUsuario es opcional: si no viene se usa el del JWT.
 * Solo un ADMIN puede comprar a nombre de otro usuario.
 */
public record CompraRequest(
        @Positive(message = "debe ser positivo") Long idUsuario,
        @NotNull(message = "es obligatorio") @Positive(message = "debe ser positivo") Long idVideojuego,
        @NotNull(message = "es obligatorio") @DecimalMin(value = "0.01", message = "debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "maximo 2 decimales") BigDecimal montoTotal) {
}
