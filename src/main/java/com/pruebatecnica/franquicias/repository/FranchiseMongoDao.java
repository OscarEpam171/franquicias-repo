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

/**
 * Encapsula las mutaciones sobre los arreglos embebidos (sucursales y
 * productos) de un {@link Franchise} usando operadores atomicos de MongoDB
 * ($push, $pull, $set con arrayFilters) en lugar de leer-modificar-guardar
 * todo el documento. Esto evita condiciones de carrera cuando dos peticiones
 * modifican la misma franquicia al mismo tiempo (p. ej. dos ajustes de stock
 * concurrentes sobre el mismo producto).
 *
 * <p>Nota de implementacion (arrayFilters): los filtros de arreglo se
 * construyen con el overload {@code filterArray(CriteriaDefinition)}, usando
 * el identificador como prefijo del campo (p. ej. {@code "branch.id"}). El
 * overload {@code filterArray(String identifier, Object expression)} de
 * Spring Data MongoDB envuelve el segundo argumento sin convertirlo, por lo
 * que pasarle un {@link Criteria} directamente produce un
 * {@code CodecConfigurationException} al intentar serializarlo a BSON.</p>
 *
 * <p>Nota de implementacion (atomicidad real): un {@code arrayFilters} que no
 * matchea ningun elemento NO hace fallar la operacion ni el {@code findAndModify}
 * si el documento de nivel superior (filtrado solo por {@code _id}) sigue
 * existiendo; simplemente no modifica esa parte del documento, y el llamador
 * recibiria el documento intacto como si la operacion hubiese sido exitosa.
 * Para que una sucursal/producto eliminado por otra peticion concurrente
 * justo entre la validacion de existencia (en el service) y esta mutacion se
 * traduzca en un {@code Mono} vacio (y no en un 200 silencioso sin efecto),
 * la condicion de existencia del sub-documento objetivo se incluye tambien en
 * el {@code Query} de nivel superior del {@code findAndModify}, no solo en
 * los {@code arrayFilters}.</p>
 */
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
        // El Query exige que la sucursal exista en este mismo paso atomico
        // (no solo en la validacion previa del service): si fue eliminada
        // justo antes, el findAndModify no matchea nada y retorna vacio.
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
