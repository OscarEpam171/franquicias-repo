package com.pruebatecnica.franquicias.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateFranchiseRequest(
        @NotBlank(message = "El nombre de la franquicia es obligatorio")
        @Size(max = 150, message = "El nombre de la franquicia no puede superar los 150 caracteres")
        String name) {
}
