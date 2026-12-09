package com.example.ms_compras.repository;

import com.example.ms_compras.model.Videojuego;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VideojuegoRepository extends JpaRepository<Videojuego, Long> {

    /** Consulta derivada: SELECT ... WHERE lower(plataforma) = lower(?) */
    Page<Videojuego> findByPlataformaIgnoreCase(String plataforma, Pageable pageable);

    boolean existsByTituloIgnoreCaseAndPlataformaIgnoreCase(String titulo, String plataforma);

    boolean existsByTituloIgnoreCaseAndPlataformaIgnoreCaseAndIdNot(String titulo, String plataforma, Long id);

    /**
     * SELECT ... FOR UPDATE: bloquea la fila mientras se descuenta stock, para que dos compras
     * simultaneas del mismo videojuego no vendan mas unidades de las que hay.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Videojuego v where v.id = :id")
    Optional<Videojuego> findByIdParaActualizar(@Param("id") Long id);
}
