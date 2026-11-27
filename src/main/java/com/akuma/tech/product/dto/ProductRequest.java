package com.akuma.tech.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProductRequest(
	@NotBlank @Size(max = 255) String nombre,
	@NotNull @Positive Long precio,
	@NotBlank @Size(max = 2048) String imagen,
	@Size(max = 5000) String descripcion
) {
}
