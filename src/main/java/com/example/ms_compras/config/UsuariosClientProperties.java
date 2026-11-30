package com.example.ms_compras.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Configuracion del cliente HTTP hacia ms-usuarios (prefijo "clients.usuarios"). */
@Validated
@ConfigurationProperties(prefix = "clients.usuarios")
public record UsuariosClientProperties(
        @NotBlank String url,
        @DefaultValue("3s") Duration connectTimeout,
        @DefaultValue("5s") Duration readTimeout) {
}
