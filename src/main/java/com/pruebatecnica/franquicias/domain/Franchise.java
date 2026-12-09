package com.pruebatecnica.franquicias.domain;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Raiz de agregado persistida en MongoDB. Una franquicia contiene su listado
 * de sucursales embebido en el mismo documento, lo cual evita joins y encaja
 * de forma natural con la jerarquia franquicia -&gt; sucursal -&gt; producto.
 */
@Document(collection = "franchises")
public record Franchise(@Id String id, String name, List<Branch> branches) {

    public Franchise withName(String newName) {
        return new Franchise(id, newName, branches);
    }
}
