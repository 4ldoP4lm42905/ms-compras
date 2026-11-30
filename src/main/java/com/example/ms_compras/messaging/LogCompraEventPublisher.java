package com.example.ms_compras.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Desarrollo local sin AWS (aws.sqs.enabled=false): solo registra el mensaje. */
@Component
@ConditionalOnProperty(name = "aws.sqs.enabled", havingValue = "false", matchIfMissing = true)
public class LogCompraEventPublisher implements CompraEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LogCompraEventPublisher.class);

    @Override
    public void publicar(CompraCreadaEvent evento) {
        log.info("[SQS deshabilitado] Mensaje que se enviaria: {}", evento.toJson());
    }
}
