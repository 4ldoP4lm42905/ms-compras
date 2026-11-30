package com.example.ms_compras.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envia el mensaje a la cola SOLO despues de que la compra quedo guardada (AFTER_COMMIT):
 * si la transaccion falla, no se publica un mensaje de una compra inexistente.
 */
@Component
public class CompraCreadaListener {

    private static final Logger log = LoggerFactory.getLogger(CompraCreadaListener.class);

    private final CompraEventPublisher publisher;

    public CompraCreadaListener(CompraEventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alCrearCompra(CompraCreadaEvent evento) {
        try {
            publisher.publicar(evento);
        } catch (RuntimeException e) {
            // La compra queda PENDIENTE y se puede reprocesar; no se rompe la respuesta al cliente.
            log.error("No se pudo publicar la compra {} en la cola: {}", evento.idCompra(), e.getMessage());
        }
    }
}
