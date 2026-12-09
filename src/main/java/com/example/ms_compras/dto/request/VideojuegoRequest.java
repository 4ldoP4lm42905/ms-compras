package com.example.ms_compras.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Alta (POST) y actualizacion completa (PUT) de un videojuego del catalogo. */
public record VideojuegoRequest(
        @NotBlank(message = "es obligatorio") @Size(max = 120) String titulo,
        @NotBlank(message = "es obligatoria") @Size(max = 40) String plataforma,
        @NotNull(message = "es obligatorio") @DecimalMin(value = "0.01", message = "debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "maximo 2 decimales") BigDecimal precio,
        @NotNull(message = "es obligatorio") @PositiveOrZero(message = "no puede ser negativo") Integer stock) {
}
