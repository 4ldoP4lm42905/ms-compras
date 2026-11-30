package com.example.ms_compras.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reglas de dominio de la entidad Compra. */
class CompraTest {

    @Test
    void nuevaCompraEstaPendiente() {
        assertThat(new Compra(1L, 2L, new BigDecimal("100.00")).getEstado()).isEqualTo(EstadoCompra.PENDIENTE);
    }

    @Test
    void pendientePuedePasarAProcesadaYEsIdempotente() {
        Compra c = new Compra(1L, 2L, BigDecimal.TEN);
        c.cambiarEstado(EstadoCompra.PROCESADA);
        c.cambiarEstado(EstadoCompra.PROCESADA);   // reintento de la Lambda: no falla
        assertThat(c.getEstado()).isEqualTo(EstadoCompra.PROCESADA);
        assertThat(c.getFechaProcesada()).isNotNull();
    }

    @Test
    void procesadaNoPuedeCambiarAOtroEstado() {
        Compra c = new Compra(1L, 2L, BigDecimal.TEN);
        c.cambiarEstado(EstadoCompra.PROCESADA);
        assertThatThrownBy(() -> c.cambiarEstado(EstadoCompra.RECHAZADA)).isInstanceOf(IllegalStateException.class);
    }
}
