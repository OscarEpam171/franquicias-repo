package com.pruebatecnica.franquicias.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO generico reutilizado para renombrar una franquicia, una sucursal o un
 * producto (los tres casos extra del enunciado comparten la misma forma).
 */
public record UpdateNameRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String name) {
}
