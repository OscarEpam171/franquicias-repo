package com.pruebatecnica.franquicias.domain;

import java.util.List;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Sucursal de una franquicia. Es un sub-documento embebido dentro de
 * {@link Franchise}; su {@code id} es generado por la aplicacion (UUID).
 *
 * <p>Spring Data MongoDB trata por convencion cualquier propiedad llamada
 * {@code id} como identificador y la renombra a {@code _id} en el documento
 * almacenado, incluso en sub-documentos embebidos (no solo en la raiz del
 * agregado). Se fija explicitamente con {@code @Field("id")} para que el
 * nombre en MongoDB coincida siempre con el nombre expuesto en la API y con
 * los filtros de arreglo atomicos de {@code FranchiseMongoDao}.</p>
 */
public record Branch(@Field("id") String id, String name, List<Product> products) {

    public Branch withName(String newName) {
        return new Branch(id, newName, products);
    }
}
