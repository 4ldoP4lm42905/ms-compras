package com.example.ms_compras.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Entidad JPA de una compra (tabla "compras"). No se expone en la API (ver dto.response.CompraResponse).
 *
 * Relacion N ── 1 con Videojuego: muchas compras pueden ser del mismo videojuego.
 * Esta entidad es la duena de la relacion: la columna compras.videojuego_id es la FK a videojuegos.id.
 *
 * idUsuario NO es una relacion JPA: el usuario vive en otra base de datos (bd_usuarios, de ms-usuarios).
 * Entre microservicios la referencia es solo por id y se valida via REST (patron "database per service").
 */
@Entity
@Table(name = "compras", indexes = {
        @Index(name = "idx_compras_usuario", columnList = "idUsuario"),
        @Index(name = "idx_compras_videojuego", columnList = "videojuego_id")})
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long idUsuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "videojuego_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_compra_videojuego"))
    private Videojuego videojuego;

    @Column(nullable = false)
    private Integer cantidad;

    /** Precio del videojuego al momento de la compra (si despues cambia el precio, la compra no cambia). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    /** precioUnitario x cantidad. Dinero: BigDecimal, nunca double */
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

    /** Crea la compra tomando el precio vigente del catalogo y calculando el total. */
    public Compra(Long idUsuario, Videojuego videojuego, int cantidad) {
        this.idUsuario = idUsuario;
        this.videojuego = videojuego;
        this.cantidad = cantidad;
        this.precioUnitario = videojuego.getPrecio();
        this.montoTotal = videojuego.getPrecio().multiply(BigDecimal.valueOf(cantidad));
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
    public Videojuego getVideojuego() { return videojuego; }
    public Integer getCantidad() { return cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public BigDecimal getMontoTotal() { return montoTotal; }
    public EstadoCompra getEstado() { return estado; }
    public Instant getFechaCompra() { return fechaCompra; }
    public Instant getFechaProcesada() { return fechaProcesada; }
}
