package com.pruebatecnica.franquicias.domain;

import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Producto ofertado en una sucursal. Es un sub-documento embebido dentro de
 * {@link Branch}; su {@code id} es generado por la aplicacion (UUID).
 *
 * <p>Ver la nota sobre {@code @Field("id")} en {@link Branch}: sin esta
 * anotacion, Spring Data MongoDB renombraria este campo a {@code _id} en el
 * documento almacenado por convencion.</p>
 */
public record Product(@Field("id") String id, String name, int stock) {

    public Product withName(String newName) {
        return new Product(id, newName, stock);
    }

    public Product withStock(int newStock) {
        return new Product(id, name, newStock);
    }
}
