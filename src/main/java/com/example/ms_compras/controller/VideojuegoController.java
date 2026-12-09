package com.example.ms_compras.controller;

import com.example.ms_compras.dto.request.VideojuegoRequest;
import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.dto.response.VideojuegoResponse;
import com.example.ms_compras.service.VideojuegoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Recurso REST /api/videojuegos (catalogo). CRUD completo:
 * lectura para cualquier usuario autenticado; alta, modificacion y baja solo ADMIN.
 */
@RestController
@RequestMapping("/api/videojuegos")
@Tag(name = "Videojuegos")
public class VideojuegoController {

    private final VideojuegoService videojuegoService;

    public VideojuegoController(VideojuegoService videojuegoService) {
        this.videojuegoService = videojuegoService;
    }

    @Operation(summary = "Listar el catalogo (paginado, filtro opcional por plataforma). Ej: ?plataforma=PS5&sort=precio,asc")
    @GetMapping
    public PagedModel<VideojuegoResponse> listar(
            @RequestParam(required = false) String plataforma,
            @PageableDefault(size = 20, sort = "titulo", direction = Sort.Direction.ASC) Pageable pageable) {
        return new PagedModel<>(videojuegoService.listar(plataforma, pageable));
    }

    @Operation(summary = "Obtener un videojuego")
    @GetMapping("/{id}")
    public VideojuegoResponse obtener(@PathVariable Long id) {
        return videojuegoService.obtener(id);
    }

    @Operation(summary = "Agregar un videojuego al catalogo (ADMIN)")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VideojuegoResponse> crear(@Valid @RequestBody VideojuegoRequest request) {
        VideojuegoResponse creado = videojuegoService.crear(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @Operation(summary = "Actualizar un videojuego (ADMIN)")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public VideojuegoResponse actualizar(@PathVariable Long id, @Valid @RequestBody VideojuegoRequest request) {
        return videojuegoService.actualizar(id, request);
    }

    @Operation(summary = "Eliminar un videojuego sin compras (ADMIN)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        videojuegoService.eliminar(id);
    }

    @Operation(summary = "Compras de un videojuego (ADMIN) - recorre la relacion 1 a N")
    @GetMapping("/{id}/compras")
    @PreAuthorize("hasRole('ADMIN')")
    public PagedModel<CompraResponse> compras(
            @PathVariable Long id,
            @PageableDefault(size = 20, sort = "fechaCompra", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(videojuegoService.compras(id, pageable));
    }
}
