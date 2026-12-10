package com.pruebatecnica.franquicias.exception;

import java.util.List;
import org.springframework.http.HttpStatus;

public class RequestValidationException extends ApiException {

    private final List<String> errors;

    public RequestValidationException(List<String> errors) {
        super(HttpStatus.BAD_REQUEST, "La solicitud contiene datos invalidos");
        this.errors = errors;
    }

    public List<String> getErrors() {
        return errors;
    }
}
