package com.example.ms_compras.repository;

import com.example.ms_compras.model.Compra;
import com.example.ms_compras.model.EstadoCompra;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    Page<Compra> findByIdUsuario(Long idUsuario, Pageable pageable);

    Page<Compra> findByEstado(EstadoCompra estado, Pageable pageable);

    Page<Compra> findByIdUsuarioAndEstado(Long idUsuario, EstadoCompra estado, Pageable pageable);
}
