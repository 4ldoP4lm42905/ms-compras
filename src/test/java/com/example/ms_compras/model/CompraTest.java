package com.example.ms_compras.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reglas de dominio de Compra y Videojuego (pruebas unitarias, sin Spring). */
class CompraTest {

    private static Videojuego juego(int stock) {
        return new Videojuego("Juego", "PC", new BigDecimal("10000.00"), stock);
    }

    @Test
    void nuevaCompraEstaPendienteYCalculaElTotal() {
        Compra c = new Compra(1L, juego(5), 3);
        assertThat(c.getEstado()).isEqualTo(EstadoCompra.PENDIENTE);
        assertThat(c.getPrecioUnitario()).isEqualByComparingTo("10000");
        assertThat(c.getMontoTotal()).isEqualByComparingTo("30000");
    }

    @Test
    void pendientePuedePasarAProcesadaYEsIdempotente() {
        Compra c = new Compra(1L, juego(5), 1);
        c.cambiarEstado(EstadoCompra.PROCESADA);
        c.cambiarEstado(EstadoCompra.PROCESADA);   // reintento de la Lambda: no falla
        assertThat(c.getEstado()).isEqualTo(EstadoCompra.PROCESADA);
        assertThat(c.getFechaProcesada()).isNotNull();
    }

    @Test
    void procesadaNoPuedeCambiarAOtroEstado() {
        Compra c = new Compra(1L, juego(5), 1);
        c.cambiarEstado(EstadoCompra.PROCESADA);
        assertThatThrownBy(() -> c.cambiarEstado(EstadoCompra.RECHAZADA)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void descontarStockValidaDisponibilidad() {
        Videojuego v = juego(2);
        v.descontarStock(2);
        assertThat(v.getStock()).isZero();
        assertThatThrownBy(() -> v.descontarStock(1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Stock insuficiente");
    }
}
