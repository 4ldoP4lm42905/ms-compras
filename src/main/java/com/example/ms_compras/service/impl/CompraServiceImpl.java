package com.example.ms_compras.service.impl;

import com.example.ms_compras.client.UsuarioClient;
import com.example.ms_compras.dto.request.CompraRequest;
import com.example.ms_compras.dto.response.CompraResponse;
import com.example.ms_compras.dto.response.UsuarioResumen;
import com.example.ms_compras.exception.RecursoNoEncontradoException;
import com.example.ms_compras.mapper.CompraMapper;
import com.example.ms_compras.messaging.CompraCreadaEvent;
import com.example.ms_compras.model.Compra;
import com.example.ms_compras.model.EstadoCompra;
import com.example.ms_compras.model.Videojuego;
import com.example.ms_compras.repository.CompraRepository;
import com.example.ms_compras.repository.VideojuegoRepository;
import com.example.ms_compras.security.UsuarioAutenticado;
import com.example.ms_compras.service.CompraService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CompraServiceImpl implements CompraService {

    private final CompraRepository repository;
    private final UsuarioClient usuarioClient;
    private final CompraMapper mapper;
    private final ApplicationEventPublisher eventos;
    private final VideojuegoRepository videojuegoRepository;

    public CompraServiceImpl(CompraRepository repository, UsuarioClient usuarioClient,
                             CompraMapper mapper, ApplicationEventPublisher eventos,
                             VideojuegoRepository videojuegoRepository) {
        this.repository = repository;
        this.videojuegoRepository = videojuegoRepository;
        this.usuarioClient = usuarioClient;
        this.mapper = mapper;
        this.eventos = eventos;
    }

    @Override
    public Page<CompraResponse> listar(UsuarioAutenticado solicitante, Long idUsuario, EstadoCompra estado,
                                       Pageable pageable) {
        Long filtroUsuario = solicitante.puedeVerTodo() ? idUsuario : solicitante.id();
        Page<Compra> pagina;
        if (filtroUsuario != null && estado != null) {
            pagina = repository.findByIdUsuarioAndEstado(filtroUsuario, estado, pageable);
        } else if (filtroUsuario != null) {
            pagina = repository.findByIdUsuario(filtroUsuario, pageable);
        } else if (estado != null) {
            pagina = repository.findByEstado(estado, pageable);
        } else {
            pagina = repository.findAll(pageable);
        }
        return pagina.map(mapper::toResponse);
    }

    @Override
    public CompraResponse obtener(Long id, UsuarioAutenticado solicitante) {
        Compra compra = buscar(id);
        if (!solicitante.puedeVerTodo() && !compra.getIdUsuario().equals(solicitante.id())) {
            throw new AccessDeniedException("No puedes ver compras de otro usuario");
        }
        return mapper.toResponse(compra);
    }

    /**
     * 1) Determina el comprador (el del token, o el indicado si es ADMIN)
     * 2) Lo valida en ms-usuarios (sincrono, con el JWT propagado)
     * 3) Bloquea el videojuego (SELECT ... FOR UPDATE), descuenta stock y calcula el total con su precio
     * 4) Guarda la compra PENDIENTE (relacion ManyToOne con el videojuego)
     * 5) Publica CompraCreadaEvent -> tras el commit se envia a SQS -> Lambda -> PROCESADA
     */
    @Override
    @Transactional
    public CompraResponse crear(CompraRequest request, UsuarioAutenticado solicitante) {
        Long idUsuario = request.idUsuario() != null ? request.idUsuario() : solicitante.id();
        if (idUsuario == null) {
            throw new IllegalArgumentException("idUsuario es obligatorio para este tipo de token");
        }
        if (!solicitante.esAdmin() && !idUsuario.equals(solicitante.id())) {
            throw new AccessDeniedException("Solo un ADMIN puede comprar a nombre de otro usuario");
        }

        if (!videojuegoRepository.existsById(request.idVideojuego())) {
            throw new RecursoNoEncontradoException("Videojuego", request.idVideojuego());
        }
        UsuarioResumen usuario = usuarioClient.obtenerUsuario(idUsuario);

        Videojuego videojuego = videojuegoRepository.findByIdParaActualizar(request.idVideojuego())
                .orElseThrow(() -> new RecursoNoEncontradoException("Videojuego", request.idVideojuego()));
        int cantidad = request.cantidadOPorDefecto();
        videojuego.descontarStock(cantidad);
        Compra compra = repository.save(new Compra(idUsuario, videojuego, cantidad));

        eventos.publishEvent(new CompraCreadaEvent(compra.getId(), idUsuario,
                usuario != null ? usuario.email() : null, videojuego.getId(),
                compra.getMontoTotal(), compra.getFechaCompra()));
        return mapper.toResponse(compra);
    }

    @Override
    @Transactional
    public CompraResponse actualizarEstado(Long id, EstadoCompra estado) {
        Compra compra = buscar(id);
        compra.cambiarEstado(estado);
        return mapper.toResponse(compra);
    }

    private Compra buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Compra", id));
    }
}
