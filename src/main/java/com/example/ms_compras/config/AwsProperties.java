package com.example.ms_compras.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Configuracion AWS (prefijo "aws"): region y cola SQS. */
@ConfigurationProperties(prefix = "aws")
public record AwsProperties(
        @DefaultValue("us-east-1") String region,
        @DefaultValue Sqs sqs) {

    public record Sqs(
            @DefaultValue("false") boolean enabled,
            @DefaultValue("compras-queue") String queueName) {
    }
}
