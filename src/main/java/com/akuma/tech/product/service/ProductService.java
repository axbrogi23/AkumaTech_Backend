package com.akuma.tech.product.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.akuma.tech.product.dto.ProductRequest;
import com.akuma.tech.product.dto.ProductResponse;
import com.akuma.tech.product.model.Product;
import com.akuma.tech.product.repository.ProductRepository;

@Service
public class ProductService {

	private final ProductRepository productRepository;

	public ProductService(ProductRepository productRepository) {
		this.productRepository = productRepository;
	}

	public List<ProductResponse> findAll() {
		return productRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
			.stream()
			.map(this::toResponse)
			.toList();
	}

	public ProductResponse findById(Long id) {
		return toResponse(requireProduct(id));
	}

	public ProductResponse create(ProductRequest request) {
		Product product = new Product();
		applyRequest(product, request);
		return toResponse(productRepository.save(product));
	}

	public ProductResponse update(Long id, ProductRequest request) {
		Product product = requireProduct(id);
		applyRequest(product, request);
		return toResponse(productRepository.save(product));
	}

	public void delete(Long id) {
		productRepository.delete(requireProduct(id));
	}

	private Product requireProduct(Long id) {
		return productRepository.findById(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
	}

	private void applyRequest(Product product, ProductRequest request) {
		product.setNombre(request.nombre().trim());
		product.setPrecio(request.precio());
		product.setImagen(request.imagen().trim());
		product.setDescripcion(request.descripcion() == null ? "" : request.descripcion().trim());
	}

	private ProductResponse toResponse(Product product) {
		return new ProductResponse(
			product.getId(),
			product.getNombre(),
			product.getPrecio(),
			product.getImagen(),
			product.getDescripcion()
		);
	}
}
