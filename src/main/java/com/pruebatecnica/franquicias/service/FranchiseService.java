package com.pruebatecnica.franquicias.service;

import com.pruebatecnica.franquicias.domain.BranchTopProduct;
import com.pruebatecnica.franquicias.domain.Franchise;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface FranchiseService {

    Mono<Franchise> createFranchise(String name);

    Mono<Franchise> getFranchise(String franchiseId);

    Flux<Franchise> listFranchises();

    Mono<Franchise> addBranch(String franchiseId, String branchName);

    Mono<Franchise> addProduct(String franchiseId, String branchId, String productName, int stock);

    Mono<Franchise> removeProduct(String franchiseId, String branchId, String productId);

    Mono<Franchise> updateProductStock(String franchiseId, String branchId, String productId, int newStock);

    Mono<Franchise> renameFranchise(String franchiseId, String newName);

    Mono<Franchise> renameBranch(String franchiseId, String branchId, String newName);

    Mono<Franchise> renameProduct(String franchiseId, String branchId, String productId, String newName);

    /**
     * Para una franquicia puntual, retorna el producto con mas stock de cada
     * una de sus sucursales.
     */
    Flux<BranchTopProduct> topStockProductPerBranch(String franchiseId);
}
