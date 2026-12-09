package com.example.ms_compras.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Catalogo de videojuegos (tabla "videojuegos").
 *
 * Relacion 1 ── N con Compra: un videojuego puede aparecer en muchas compras.
 *  - Lado "uno" (este): @OneToMany(mappedBy = "videojuego") -> NO crea columna, solo navega la relacion.
 *  - Lado "muchos" (Compra): @ManyToOne + @JoinColumn(name = "videojuego_id") -> es el dueno de la FK.
 */
@Entity
@Table(name = "videojuegos",
       uniqueConstraints = @UniqueConstraint(name = "uk_videojuego_titulo_plataforma",
                                             columnNames = {"titulo", "plataforma"}))
public class Videojuego {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 40)
    private String plataforma;

    /** Precio unitario: BigDecimal, nunca double */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private Integer stock;

    /**
     * Compras de este videojuego. LAZY: no se cargan salvo que se pidan.
     * Sin cascade de borrado: un videojuego con compras no se puede eliminar (regla del servicio).
     */
    @OneToMany(mappedBy = "videojuego", fetch = FetchType.LAZY)
    private List<Compra> compras = new ArrayList<>();

    protected Videojuego() {
        // requerido por JPA
    }

    public Videojuego(String titulo, String plataforma, BigDecimal precio, Integer stock) {
        this.titulo = titulo;
        this.plataforma = plataforma;
        this.precio = precio;
        this.stock = stock;
    }

    /** Regla de dominio: descuenta stock; falla si no alcanza. */
    public void descontarStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }
        if (stock < cantidad) {
            throw new IllegalStateException("Stock insuficiente para '" + titulo + "': quedan " + stock);
        }
        this.stock -= cantidad;
    }

    public void actualizar(String titulo, String plataforma, BigDecimal precio, Integer stock) {
        this.titulo = titulo;
        this.plataforma = plataforma;
        this.precio = precio;
        this.stock = stock;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getPlataforma() { return plataforma; }
    public BigDecimal getPrecio() { return precio; }
    public Integer getStock() { return stock; }
    public List<Compra> getCompras() { return compras; }
}
