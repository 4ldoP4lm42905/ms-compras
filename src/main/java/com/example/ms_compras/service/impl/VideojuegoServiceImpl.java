package com.example.ms_compras.service.impl;

import com.example.ms_compras.dto.request.VideojuegoRequest;
import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.dto.response.VideojuegoResponse;
import com.example.ms_compras.exception.ConflictoException;
import com.example.ms_compras.exception.RecursoNoEncontradoException;
import com.example.ms_compras.mapper.CompraMapper;
import com.example.ms_compras.mapper.VideojuegoMapper;
import com.example.ms_compras.model.Videojuego;
import com.example.ms_compras.repository.CompraRepository;
import com.example.ms_compras.repository.VideojuegoRepository;
import com.example.ms_compras.service.VideojuegoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VideojuegoServiceImpl implements VideojuegoService {

    private final VideojuegoRepository repository;
    private final CompraRepository compraRepository;
    private final VideojuegoMapper mapper;
    private final CompraMapper compraMapper;

    public VideojuegoServiceImpl(VideojuegoRepository repository, CompraRepository compraRepository,
                                 VideojuegoMapper mapper, CompraMapper compraMapper) {
        this.repository = repository;
        this.compraRepository = compraRepository;
        this.mapper = mapper;
        this.compraMapper = compraMapper;
    }

    @Override
    public Page<VideojuegoResponse> listar(String plataforma, Pageable pageable) {
        Page<Videojuego> pagina = (plataforma == null || plataforma.isBlank())
                ? repository.findAll(pageable)
                : repository.findByPlataformaIgnoreCase(plataforma, pageable);
        return pagina.map(mapper::toResponse);
    }

    @Override
    public VideojuegoResponse obtener(Long id) {
        return mapper.toResponse(buscar(id));
    }

    @Override
    @Transactional
    public VideojuegoResponse crear(VideojuegoRequest request) {
        if (repository.existsByTituloIgnoreCaseAndPlataformaIgnoreCase(request.titulo(), request.plataforma())) {
            throw new ConflictoException("Ya existe '" + request.titulo() + "' para " + request.plataforma());
        }
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    @Override
    @Transactional
    public VideojuegoResponse actualizar(Long id, VideojuegoRequest request) {
        Videojuego videojuego = buscar(id);
        if (repository.existsByTituloIgnoreCaseAndPlataformaIgnoreCaseAndIdNot(request.titulo(), request.plataforma(), id)) {
            throw new ConflictoException("Ya existe '" + request.titulo() + "' para " + request.plataforma());
        }
        videojuego.actualizar(request.titulo().trim(), request.plataforma().trim(), request.precio(), request.stock());
        return mapper.toResponse(videojuego);   // dirty checking: el UPDATE se hace al cerrar la transaccion
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Videojuego videojuego = buscar(id);
        if (compraRepository.existsByVideojuegoId(id)) {
            throw new ConflictoException("No se puede eliminar '" + videojuego.getTitulo()
                    + "': tiene compras asociadas");
        }
        repository.delete(videojuego);
    }

    @Override
    public Page<CompraResponse> compras(Long id, Pageable pageable) {
        buscar(id);
        return compraRepository.findByVideojuegoId(id, pageable).map(compraMapper::toResponse);
    }

    private Videojuego buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Videojuego", id));
    }
}
