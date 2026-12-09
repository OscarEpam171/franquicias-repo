package com.pruebatecnica.franquicias.exception;

import org.springframework.http.HttpStatus;

public class BranchNotFoundException extends ApiException {

    public BranchNotFoundException(String franchiseId, String branchId) {
        super(HttpStatus.NOT_FOUND,
                "No existe una sucursal con id '%s' en la franquicia '%s'".formatted(branchId, franchiseId));
    }
}
