package com.example.ms_compras.controller;

import com.example.ms_compras.dto.request.CompraRequest;
import com.example.ms_compras.dto.request.EstadoRequest;
import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.model.EstadoCompra;
import com.example.ms_compras.security.UsuarioAutenticado;
import com.example.ms_compras.service.CompraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/** Recurso REST /api/compras. Solo traduce HTTP <-> servicio; sin logica de negocio. */
@RestController
@RequestMapping("/api/compras")
@Tag(name = "Compras")
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    @Operation(summary = "Listar compras (paginado y filtrable). Ej: ?estado=PROCESADA&page=0&size=10")
    @GetMapping
    public PagedModel<CompraResponse> listar(
            @Parameter(hidden = true) UsuarioAutenticado usuario,
            @RequestParam(required = false) Long idUsuario,
            @RequestParam(required = false) EstadoCompra estado,
            @PageableDefault(size = 20, sort = "fechaCompra", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(compraService.listar(usuario, idUsuario, estado, pageable));
    }

    @Operation(summary = "Obtener una compra (duenio, ADMIN o servicio)")
    @GetMapping("/{id}")
    public CompraResponse obtener(@PathVariable Long id, @Parameter(hidden = true) UsuarioAutenticado usuario) {
        return compraService.obtener(id, usuario);
    }

    @Operation(summary = "Registrar una compra (queda PENDIENTE hasta que la Lambda la procesa) - demo EP3")
    @PostMapping
    public ResponseEntity<CompraResponse> crear(@Valid @RequestBody CompraRequest request,
                                                @Parameter(hidden = true) UsuarioAutenticado usuario) {
        CompraResponse creada = compraService.crear(request, usuario);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(location).body(creada);
    }

    @Operation(summary = "Actualizar el estado (callback de la Lambda con rol SERVICE, o ADMIN)")
    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('SERVICE', 'ADMIN')")
    public CompraResponse actualizarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest request) {
        return compraService.actualizarEstado(id, request.estado());
    }
}
