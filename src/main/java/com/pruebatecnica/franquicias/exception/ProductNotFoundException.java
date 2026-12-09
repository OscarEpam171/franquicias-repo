package com.pruebatecnica.franquicias.exception;

import org.springframework.http.HttpStatus;

public class ProductNotFoundException extends ApiException {

    public ProductNotFoundException(String franchiseId, String branchId, String productId) {
        super(HttpStatus.NOT_FOUND,
                "No existe un producto con id '%s' en la sucursal '%s' de la franquicia '%s'"
                        .formatted(productId, branchId, franchiseId));
    }
}
