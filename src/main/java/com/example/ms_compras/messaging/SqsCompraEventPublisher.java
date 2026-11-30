package com.example.ms_compras.messaging;

import com.example.ms_compras.config.AwsProperties;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.util.Map;

/**
 * Productor SQS. Credenciales: cadena por defecto del SDK (en EC2 de AWS Academy,
 * el perfil de instancia LabInstanceProfile via IMDS). No hay claves en el codigo.
 */
@Component
@ConditionalOnProperty(name = "aws.sqs.enabled", havingValue = "true")
public class SqsCompraEventPublisher implements CompraEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(SqsCompraEventPublisher.class);

    private final SqsClient sqs;
    private final String queueName;
    private volatile String queueUrl;

    public SqsCompraEventPublisher(AwsProperties aws) {
        this.sqs = SqsClient.builder().region(Region.of(aws.region())).build();
        this.queueName = aws.sqs().queueName();
    }

    @Override
    public void publicar(CompraCreadaEvent evento) {
        String messageId = sqs.sendMessage(SendMessageRequest.builder()
                .queueUrl(queueUrl())
                .messageBody(evento.toJson())
                .messageAttributes(Map.of("tipoEvento", MessageAttributeValue.builder()
                        .dataType("String").stringValue("CompraCreada").build()))
                .build()).messageId();
        log.info("Compra {} publicada en SQS '{}' (messageId={})", evento.idCompra(), queueName, messageId);
    }

    private String queueUrl() {
        if (queueUrl == null) {
            queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder().queueName(queueName).build()).queueUrl();
        }
        return queueUrl;
    }

    @PreDestroy
    void cerrar() {
        sqs.close();
    }
}
