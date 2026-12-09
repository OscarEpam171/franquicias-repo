package com.pruebatecnica.franquicias.repository;

import com.pruebatecnica.franquicias.domain.Franchise;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

/**
 * Operaciones basicas de CRUD sobre la raiz de agregado Franchise
 * (insertar, buscar por id, verificar existencia). Las mutaciones sobre los
 * sub-documentos embebidos (sucursales/productos) se hacen de forma atomica
 * en {@link FranchiseMongoDao}.
 */
public interface FranchiseRepository extends ReactiveMongoRepository<Franchise, String> {
}
