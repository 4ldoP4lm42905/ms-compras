package com.example.ms_compras.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

/** Entidad JPA de una compra. No se expone en la API (ver dto.response.CompraResponse). */
@Entity
@Table(name = "compras", indexes = @Index(name = "idx_compras_usuario", columnList = "idUsuario"))
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long idUsuario;

    @Column(nullable = false)
    private Long idVideojuego;

    /** Dinero: BigDecimal, nunca double */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montoTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCompra estado = EstadoCompra.PENDIENTE;

    @Column(nullable = false, updatable = false)
    private Instant fechaCompra;

    private Instant fechaProcesada;

    @PrePersist
    void alCrear() {
        this.fechaCompra = Instant.now();
    }

    protected Compra() {
        // requerido por JPA
    }

    public Compra(Long idUsuario, Long idVideojuego, BigDecimal montoTotal) {
        this.idUsuario = idUsuario;
        this.idVideojuego = idVideojuego;
        this.montoTotal = montoTotal;
    }

    /** Regla de dominio: solo una compra PENDIENTE puede cambiar de estado. */
    public void cambiarEstado(EstadoCompra nuevo) {
        if (this.estado == nuevo) {
            return;   // idempotente (la Lambda puede reintentar)
        }
        if (this.estado != EstadoCompra.PENDIENTE) {
            throw new IllegalStateException("La compra " + id + " ya esta " + estado);
        }
        this.estado = nuevo;
        this.fechaProcesada = Instant.now();
    }

    public Long getId() { return id; }
    public Long getIdUsuario() { return idUsuario; }
    public Long getIdVideojuego() { return idVideojuego; }
    public BigDecimal getMontoTotal() { return montoTotal; }
    public EstadoCompra getEstado() { return estado; }
    public Instant getFechaCompra() { return fechaCompra; }
    public Instant getFechaProcesada() { return fechaProcesada; }
}
