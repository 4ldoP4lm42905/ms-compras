package com.example.ms_compras.config;

import com.example.ms_compras.model.Videojuego;
import com.example.ms_compras.repository.VideojuegoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Carga un catalogo inicial de videojuegos si la tabla esta vacia (ids 1 a 5). */
@Component
public class CatalogoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoSeeder.class);

    private final VideojuegoRepository repository;

    public CatalogoSeeder(VideojuegoRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new Videojuego("The Legend of Zelda: Tears of the Kingdom", "Switch", new BigDecimal("59990"), 500),
                new Videojuego("God of War Ragnarok", "PS5", new BigDecimal("49990"), 500),
                new Videojuego("Halo Infinite", "Xbox", new BigDecimal("29990"), 500),
                new Videojuego("EA Sports FC 25", "PS5", new BigDecimal("54990"), 500),
                new Videojuego("Hollow Knight", "PC", new BigDecimal("9990"), 500)));
        log.info("Catalogo inicial creado con {} videojuegos", repository.count());
    }
}
