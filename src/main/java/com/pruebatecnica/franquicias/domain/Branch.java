package com.pruebatecnica.franquicias.domain;

import java.util.List;
import org.springframework.data.mongodb.core.mapping.Field;

public record Branch(@Field("id") String id, String name, List<Product> products) {

    public Branch withName(String newName) {
        return new Branch(id, newName, products);
    }
}
