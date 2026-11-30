package com.example.ms_compras.messaging;

import java.math.BigDecimal;
import java.time.Instant;

/** Evento de dominio publicado por el servicio cuando se registra una compra. */
public record CompraCreadaEvent(
        Long idCompra,
        Long idUsuario,
        String emailUsuario,
        Long idVideojuego,
        BigDecimal montoTotal,
        Instant fechaCompra) {

    /** Cuerpo JSON del mensaje SQS (lo consume la Lambda procesar-compras). */
    public String toJson() {
        return String.format(java.util.Locale.ROOT,
                "{\"evento\":\"CompraCreada\",\"idCompra\":%d,\"idUsuario\":%d,\"emailUsuario\":\"%s\","
                        + "\"idVideojuego\":%d,\"montoTotal\":%s,\"fechaCompra\":\"%s\"}",
                idCompra, idUsuario, emailUsuario == null ? "" : emailUsuario.replace("\"", ""),
                idVideojuego, montoTotal.toPlainString(), fechaCompra);
    }
}
