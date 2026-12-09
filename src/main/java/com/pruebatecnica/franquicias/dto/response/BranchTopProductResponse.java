package com.pruebatecnica.franquicias.dto.response;

/**
 * Respuesta del endpoint de "producto con mas stock por sucursal": indica,
 * para una sucursal puntual, cual fue el producto ganador.
 */
public record BranchTopProductResponse(String branchId, String branchName, ProductResponse product) {
}
