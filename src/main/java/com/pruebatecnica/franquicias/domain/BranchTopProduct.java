package com.pruebatecnica.franquicias.domain;

/**
 * Proyeccion de solo lectura: el producto con mayor stock dentro de una
 * sucursal especifica. No se persiste, se calcula en memoria a partir de un
 * {@link Franchise} ya cargado (ver {@code TopStockCalculator}).
 */
public record BranchTopProduct(String branchId, String branchName, Product product) {
}
