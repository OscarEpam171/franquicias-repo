package com.pruebatecnica.franquicias.repository;

import com.pruebatecnica.franquicias.domain.Franchise;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

public interface FranchiseRepository extends ReactiveMongoRepository<Franchise, String> {
}
