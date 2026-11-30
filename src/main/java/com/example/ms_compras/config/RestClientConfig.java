package com.example.ms_compras.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * RestClient dedicado a ms-usuarios.
 *  - Con Eureka: se agrega el LoadBalancerInterceptor de Spring Cloud, que traduce el host logico
 *    "ms-usuarios" a una de las replicas registradas (balanceo client-side).
 *  - Sin Eureka (compose local): llamada directa a la URL configurada.
 * No se publica un RestClient.Builder global para no interferir con el cliente interno de Eureka.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient usuariosRestClient(UsuariosClientProperties props,
                                         ObjectProvider<LoadBalancerInterceptor> loadBalancer,
                                         @Value("${eureka.client.enabled:true}") boolean eurekaHabilitado) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());

        RestClient.Builder builder = RestClient.builder().baseUrl(props.url()).requestFactory(factory);
        LoadBalancerInterceptor interceptor = eurekaHabilitado ? loadBalancer.getIfUnique() : null;
        if (interceptor != null) {
            builder.requestInterceptor(interceptor);
        }
        // Si no hubiera interceptor, en Docker Swarm "ms-usuarios" igual resuelve por el DNS interno (VIP).
        return builder.build();
    }
}
