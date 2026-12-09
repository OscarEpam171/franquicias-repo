package com.pruebatecnica.franquicias.exception;

import org.springframework.http.HttpStatus;

/**
 * Excepcion base de dominio/aplicacion. Lleva el {@link HttpStatus} con el
 * que debe responderse, para que el manejador global de errores no necesite
 * conocer cada caso particular.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
