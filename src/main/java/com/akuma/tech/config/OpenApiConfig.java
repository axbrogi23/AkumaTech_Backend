package com.akuma.tech.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

	private static final String SCHEME = "bearerAuth";

	@Bean
	public OpenAPI akumaTechOpenApi() {
		return new OpenAPI()
			.info(new Info()
				.title("AkumaTech API")
				.version("1.0")
				.description("API REST de AkumaTech: autenticacion con JWT y CRUD de productos."))
			.addSecurityItem(new SecurityRequirement().addList(SCHEME))
			.components(new Components().addSecuritySchemes(SCHEME, new SecurityScheme()
				.name(SCHEME)
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")));
	}
}
