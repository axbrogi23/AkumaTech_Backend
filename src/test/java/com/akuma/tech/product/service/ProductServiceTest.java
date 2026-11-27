package com.akuma.tech.product.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.akuma.tech.product.dto.ProductRequest;
import com.akuma.tech.product.dto.ProductResponse;
import com.akuma.tech.product.model.Product;
import com.akuma.tech.product.repository.ProductRepository;

class ProductServiceTest {

	private final ProductRepository productRepository = org.mockito.Mockito.mock(ProductRepository.class);
	private final ProductService productService = new ProductService(productRepository);

	@Test
	void createsProductWithFrontendFields() {
		when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
			Product saved = invocation.getArgument(0);
			saved.setId(15L);
			return saved;
		});

		ProductResponse response = productService.create(
			new ProductRequest("  Mouse Gamer  ", 49990L, " https://example.com/mouse.png ", "  Descripción  ")
		);

		assertEquals(15L, response.id());
		assertEquals("Mouse Gamer", response.nombre());
		assertEquals(49990L, response.precio());
		assertEquals("https://example.com/mouse.png", response.imagen());
		assertEquals("Descripción", response.descripcion());
	}

	@Test
	void readsProductById() {
		Product product = product(2L);
		when(productRepository.findById(2L)).thenReturn(Optional.of(product));

		ProductResponse response = productService.findById(2L);

		assertEquals(product.getNombre(), response.nombre());
		assertEquals(product.getPrecio(), response.precio());
	}

	@Test
	void updatesExistingProduct() {
		Product existing = product(2L);
		when(productRepository.findById(2L)).thenReturn(Optional.of(existing));
		when(productRepository.save(existing)).thenReturn(existing);

		ProductResponse response = productService.update(
			2L,
			new ProductRequest("Teclado", 100000L, "https://example.com/keyboard.png", null)
		);

		assertEquals("Teclado", response.nombre());
		assertEquals(100000L, response.precio());
		assertEquals("", response.descripcion());
	}

	@Test
	void deletesExistingProduct() {
		Product existing = product(2L);
		when(productRepository.findById(2L)).thenReturn(Optional.of(existing));

		productService.delete(2L);

		verify(productRepository).delete(existing);
	}

	@Test
	void missingProductReturnsNotFound() {
		when(productRepository.findById(999L)).thenReturn(Optional.empty());

		ResponseStatusException exception = assertThrows(
			ResponseStatusException.class,
			() -> productService.findById(999L)
		);

		assertEquals(404, exception.getStatusCode().value());
	}

	private Product product(Long id) {
		Product product = new Product();
		product.setId(id);
		product.setNombre("Product " + id);
		product.setPrecio(1000L);
		product.setImagen("https://example.com/product.png");
		product.setDescripcion("Description");
		return product;
	}
}
