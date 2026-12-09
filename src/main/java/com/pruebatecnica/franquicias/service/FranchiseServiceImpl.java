package com.pruebatecnica.franquicias.service;

import com.pruebatecnica.franquicias.domain.Branch;
import com.pruebatecnica.franquicias.domain.BranchTopProduct;
import com.pruebatecnica.franquicias.domain.Franchise;
import com.pruebatecnica.franquicias.domain.Product;
import com.pruebatecnica.franquicias.exception.BranchNotFoundException;
import com.pruebatecnica.franquicias.exception.FranchiseNotFoundException;
import com.pruebatecnica.franquicias.exception.ProductNotFoundException;
import com.pruebatecnica.franquicias.repository.FranchiseMongoDao;
import com.pruebatecnica.franquicias.repository.FranchiseRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class FranchiseServiceImpl implements FranchiseService {

    private final FranchiseRepository franchiseRepository;
    private final FranchiseMongoDao franchiseMongoDao;

    public FranchiseServiceImpl(FranchiseRepository franchiseRepository, FranchiseMongoDao franchiseMongoDao) {
        this.franchiseRepository = franchiseRepository;
        this.franchiseMongoDao = franchiseMongoDao;
    }

    @Override
    public Mono<Franchise> createFranchise(String name) {
        Franchise franchise = new Franchise(newId(), name, List.of());
        return franchiseRepository.save(franchise);
    }

    @Override
    public Mono<Franchise> getFranchise(String franchiseId) {
        return franchiseRepository.findById(franchiseId)
                .switchIfEmpty(Mono.error(new FranchiseNotFoundException(franchiseId)));
    }

    @Override
    public Flux<Franchise> listFranchises() {
        return franchiseRepository.findAll();
    }

    @Override
    public Mono<Franchise> addBranch(String franchiseId, String branchName) {
        Branch branch = new Branch(newId(), branchName, List.of());
        return requireFranchiseExists(franchiseId)
                .then(Mono.defer(() -> franchiseMongoDao.addBranch(franchiseId, branch)));
    }

    @Override
    public Mono<Franchise> addProduct(String franchiseId, String branchId, String productName, int stock) {
        Product product = new Product(newId(), productName, stock);
        return requireBranchExists(franchiseId, branchId)
                .then(Mono.defer(() -> franchiseMongoDao.addProduct(franchiseId, branchId, product)))
                .switchIfEmpty(Mono.error(new BranchNotFoundException(franchiseId, branchId)));
    }

    @Override
    public Mono<Franchise> removeProduct(String franchiseId, String branchId, String productId) {
        return requireProductExists(franchiseId, branchId, productId)
                .then(Mono.defer(() -> franchiseMongoDao.removeProduct(franchiseId, branchId, productId)))
                .switchIfEmpty(Mono.error(new ProductNotFoundException(franchiseId, branchId, productId)));
    }

    @Override
    public Mono<Franchise> updateProductStock(String franchiseId, String branchId, String productId, int newStock) {
        return requireProductExists(franchiseId, branchId, productId)
                .then(Mono.defer(() -> franchiseMongoDao.updateProductStock(franchiseId, branchId, productId, newStock)))
                .switchIfEmpty(Mono.error(new ProductNotFoundException(franchiseId, branchId, productId)));
    }

    @Override
    public Mono<Franchise> renameFranchise(String franchiseId, String newName) {
        return requireFranchiseExists(franchiseId)
                .then(Mono.defer(() -> franchiseMongoDao.renameFranchise(franchiseId, newName)));
    }

    @Override
    public Mono<Franchise> renameBranch(String franchiseId, String branchId, String newName) {
        return requireBranchExists(franchiseId, branchId)
                .then(Mono.defer(() -> franchiseMongoDao.renameBranch(franchiseId, branchId, newName)))
                .switchIfEmpty(Mono.error(new BranchNotFoundException(franchiseId, branchId)));
    }

    @Override
    public Mono<Franchise> renameProduct(String franchiseId, String branchId, String productId, String newName) {
        return requireProductExists(franchiseId, branchId, productId)
                .then(Mono.defer(() -> franchiseMongoDao.renameProduct(franchiseId, branchId, productId, newName)))
                .switchIfEmpty(Mono.error(new ProductNotFoundException(franchiseId, branchId, productId)));
    }

    @Override
    public Flux<BranchTopProduct> topStockProductPerBranch(String franchiseId) {
        return franchiseRepository.findById(franchiseId)
                .switchIfEmpty(Mono.error(new FranchiseNotFoundException(franchiseId)))
                .flatMapMany(franchise -> Flux.fromIterable(TopStockCalculator.topProductPerBranch(franchise)));
    }

    private Mono<Void> requireFranchiseExists(String franchiseId) {
        return franchiseRepository.existsById(franchiseId)
                .flatMap(exists -> Boolean.TRUE.equals(exists)
                        ? Mono.<Void>empty()
                        : Mono.<Void>error(new FranchiseNotFoundException(franchiseId)));
    }

    private Mono<Void> requireBranchExists(String franchiseId, String branchId) {
        return requireFranchiseExists(franchiseId)
                .then(Mono.defer(() -> franchiseMongoDao.branchExists(franchiseId, branchId)))
                .flatMap(exists -> Boolean.TRUE.equals(exists)
                        ? Mono.<Void>empty()
                        : Mono.<Void>error(new BranchNotFoundException(franchiseId, branchId)));
    }

    private Mono<Void> requireProductExists(String franchiseId, String branchId, String productId) {
        return requireBranchExists(franchiseId, branchId)
                .then(Mono.defer(() -> franchiseMongoDao.productExists(franchiseId, branchId, productId)))
                .flatMap(exists -> Boolean.TRUE.equals(exists)
                        ? Mono.<Void>empty()
                        : Mono.<Void>error(new ProductNotFoundException(franchiseId, branchId, productId)));
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
