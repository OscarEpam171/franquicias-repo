package com.pruebatecnica.franquicias.domain;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "franchises")
public record Franchise(@Id String id, String name, List<Branch> branches) {

    public Franchise withName(String newName) {
        return new Franchise(id, newName, branches);
    }
}
