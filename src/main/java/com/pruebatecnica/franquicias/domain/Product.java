package com.pruebatecnica.franquicias.domain;

import org.springframework.data.mongodb.core.mapping.Field;

public record Product(@Field("id") String id, String name, int stock) {

    public Product withName(String newName) {
        return new Product(id, newName, stock);
    }

    public Product withStock(int newStock) {
        return new Product(id, name, newStock);
    }
}
