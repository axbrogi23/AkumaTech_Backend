package com.akuma.tech.product.dto;

public record ProductResponse(
	Long id,
	String nombre,
	Long precio,
	String imagen,
	String descripcion
) {
}
