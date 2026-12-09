package com.pruebatecnica.franquicias.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBranchRequest(
        @NotBlank(message = "El nombre de la sucursal es obligatorio")
        @Size(max = 150, message = "El nombre de la sucursal no puede superar los 150 caracteres")
        String name) {
}
