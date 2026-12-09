package com.pruebatecnica.franquicias.exception;

import org.springframework.http.HttpStatus;

public class FranchiseNotFoundException extends ApiException {

    public FranchiseNotFoundException(String franchiseId) {
        super(HttpStatus.NOT_FOUND, "No existe una franquicia con id '%s'".formatted(franchiseId));
    }
}
