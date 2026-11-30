package com.example.ms_compras;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MsComprasApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsComprasApplication.class, args);
	}
}
