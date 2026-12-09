package com.example.ms_compras.repository;

import com.example.ms_compras.model.Compra;
import com.example.ms_compras.model.EstadoCompra;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * @EntityGraph("videojuego") trae el videojuego en el mismo SELECT (JOIN),
 * evitando el problema N+1 al listar compras con su relacion LAZY.
 */
public interface CompraRepository extends JpaRepository<Compra, Long> {

    @Override
    @EntityGraph(attributePaths = "videojuego")
    Optional<Compra> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "videojuego")
    Page<Compra> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "videojuego")
    Page<Compra> findByIdUsuario(Long idUsuario, Pageable pageable);

    @EntityGraph(attributePaths = "videojuego")
    Page<Compra> findByEstado(EstadoCompra estado, Pageable pageable);

    @EntityGraph(attributePaths = "videojuego")
    Page<Compra> findByIdUsuarioAndEstado(Long idUsuario, EstadoCompra estado, Pageable pageable);

    /** Navega la relacion ManyToOne: WHERE c.videojuego.id = ? */
    @EntityGraph(attributePaths = "videojuego")
    Page<Compra> findByVideojuegoId(Long videojuegoId, Pageable pageable);

    boolean existsByVideojuegoId(Long videojuegoId);
}
