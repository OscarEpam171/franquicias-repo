package com.pruebatecnica.franquicias.dto.response;

import com.pruebatecnica.franquicias.domain.Product;

public record ProductResponse(String id, String name, int stock) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.id(), product.name(), product.stock());
    }
}
