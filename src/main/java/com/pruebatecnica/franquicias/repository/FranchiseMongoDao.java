package com.pruebatecnica.franquicias.repository;

import com.pruebatecnica.franquicias.domain.Branch;
import com.pruebatecnica.franquicias.domain.Franchise;
import com.pruebatecnica.franquicias.domain.Product;
import org.bson.Document;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class FranchiseMongoDao {

    private static final String BRANCH_FILTER = "branch";
    private static final String PRODUCT_FILTER = "product";

    private final ReactiveMongoTemplate mongoTemplate;

    public FranchiseMongoDao(ReactiveMongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public Mono<Boolean> branchExists(String franchiseId, String branchId) {
        return mongoTemplate.exists(Query.query(branchCriteria(franchiseId, branchId)), Franchise.class);
    }

    public Mono<Boolean> productExists(String franchiseId, String branchId, String productId) {
        return mongoTemplate.exists(Query.query(productCriteria(franchiseId, branchId, productId)), Franchise.class);
    }

    public Mono<Franchise> renameFranchise(String franchiseId, String newName) {
        Query query = Query.query(Criteria.where("_id").is(franchiseId));
        Update update = new Update().set("name", newName);
        return findAndModify(query, update);
    }

    public Mono<Franchise> addBranch(String franchiseId, Branch branch) {
        Query query = Query.query(Criteria.where("_id").is(franchiseId));
        Update update = new Update().push("branches", branch);
        return findAndModify(query, update);
    }

    public Mono<Franchise> renameBranch(String franchiseId, String branchId, String newName) {
        Query query = Query.query(branchCriteria(franchiseId, branchId));
        Update update = new Update()
                .set("branches.$[branch].name", newName)
                .filterArray(branchFilter(branchId));
        return findAndModify(query, update);
    }

    public Mono<Franchise> addProduct(String franchiseId, String branchId, Product product) {
        Query query = Query.query(branchCriteria(franchiseId, branchId));
        Update update = new Update()
                .push("branches.$[branch].products", product)
                .filterArray(branchFilter(branchId));
        return findAndModify(query, update);
    }

    public Mono<Franchise> removeProduct(String franchiseId, String branchId, String productId) {
        Query query = Query.query(productCriteria(franchiseId, branchId, productId));
        Update update = new Update()
                .pull("branches.$[branch].products", new Document("id", productId))
                .filterArray(branchFilter(branchId));
        return findAndModify(query, update);
    }

    public Mono<Franchise> updateProductStock(String franchiseId, String branchId, String productId, int newStock) {
        Query query = Query.query(productCriteria(franchiseId, branchId, productId));
        Update update = new Update()
                .set("branches.$[branch].products.$[product].stock", newStock)
                .filterArray(branchFilter(branchId))
                .filterArray(productFilter(productId));
        return findAndModify(query, update);
    }

    public Mono<Franchise> renameProduct(String franchiseId, String branchId, String productId, String newName) {
        Query query = Query.query(productCriteria(franchiseId, branchId, productId));
        Update update = new Update()
                .set("branches.$[branch].products.$[product].name", newName)
                .filterArray(branchFilter(branchId))
                .filterArray(productFilter(productId));
        return findAndModify(query, update);
    }

    private static Criteria branchCriteria(String franchiseId, String branchId) {
        return Criteria.where("_id").is(franchiseId).and("branches.id").is(branchId);
    }

    private static Criteria productCriteria(String franchiseId, String branchId, String productId) {
        Criteria branchHasProduct = Criteria.where("id").is(branchId).and("products.id").is(productId);
        return Criteria.where("_id").is(franchiseId).and("branches").elemMatch(branchHasProduct);
    }

    private static Criteria branchFilter(String branchId) {
        return Criteria.where(BRANCH_FILTER + ".id").is(branchId);
    }

    private static Criteria productFilter(String productId) {
        return Criteria.where(PRODUCT_FILTER + ".id").is(productId);
    }

    private Mono<Franchise> findAndModify(Query query, Update update) {
        return mongoTemplate.findAndModify(query, update, FindAndModifyOptions.options().returnNew(true), Franchise.class);
    }
}
