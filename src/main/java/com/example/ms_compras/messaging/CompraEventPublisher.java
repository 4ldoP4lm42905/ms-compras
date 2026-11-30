package com.example.ms_compras.messaging;

/** Puerto de salida: envia el evento a la cola (SQS en AWS, log en local). */
public interface CompraEventPublisher {

    void publicar(CompraCreadaEvent evento);
}
