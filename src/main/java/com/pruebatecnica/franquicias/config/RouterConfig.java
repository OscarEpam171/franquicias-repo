package com.pruebatecnica.franquicias.config;

import com.pruebatecnica.franquicias.handler.FranchiseHandler;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RequestPredicate;
import org.springframework.web.reactive.function.server.RequestPredicates;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * Enrutamiento 100% funcional (estilo {@code RouterFunction}/{@code HandlerFunction})
 * de Spring WebFlux: en lugar de controladores anotados ({@code @RestController}),
 * las rutas se declaran de forma declarativa componiendo funciones puras que
 * llevan de un {@code ServerRequest} a un {@code Mono<ServerResponse>}.
 */
@Configuration
public class RouterConfig {

    private static final String FRANCHISE_ID = "franchiseId";
    private static final String BRANCH_ID = "branchId";
    private static final String PRODUCT_ID = "productId";

    @Bean
    @RouterOperations({
            @RouterOperation(path = "/api/v1/franchises", method = RequestMethod.GET,
                    beanClass = FranchiseHandler.class, beanMethod = "listFranchises"),
            @RouterOperation(path = "/api/v1/franchises", method = RequestMethod.POST,
                    beanClass = FranchiseHandler.class, beanMethod = "createFranchise"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}", method = RequestMethod.GET,
                    beanClass = FranchiseHandler.class, beanMethod = "getFranchise"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}", method = RequestMethod.PATCH,
                    beanClass = FranchiseHandler.class, beanMethod = "renameFranchise"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}/branches", method = RequestMethod.POST,
                    beanClass = FranchiseHandler.class, beanMethod = "addBranch"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}/branches/{branchId}", method = RequestMethod.PATCH,
                    beanClass = FranchiseHandler.class, beanMethod = "renameBranch"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}/branches/{branchId}/products", method = RequestMethod.POST,
                    beanClass = FranchiseHandler.class, beanMethod = "addProduct"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}/branches/{branchId}/products/{productId}", method = RequestMethod.DELETE,
                    beanClass = FranchiseHandler.class, beanMethod = "removeProduct"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}/branches/{branchId}/products/{productId}/stock", method = RequestMethod.PATCH,
                    beanClass = FranchiseHandler.class, beanMethod = "updateProductStock"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}/branches/{branchId}/products/{productId}/name", method = RequestMethod.PATCH,
                    beanClass = FranchiseHandler.class, beanMethod = "renameProduct"),
            @RouterOperation(path = "/api/v1/franchises/{franchiseId}/top-stock-products", method = RequestMethod.GET,
                    beanClass = FranchiseHandler.class, beanMethod = "topStockProductPerBranch"),
    })
    public RouterFunction<ServerResponse> franchiseRoutes(FranchiseHandler handler) {
        return RouterFunctions.nest(RequestPredicates.path("/api/v1/franchises"),
                RouterFunctions.route(RequestPredicates.GET(""), handler::listFranchises)
                        .andRoute(RequestPredicates.POST("").and(jsonBody()), handler::createFranchise)
                        .andRoute(RequestPredicates.GET("/{" + FRANCHISE_ID + "}"), handler::getFranchise)
                        .andRoute(RequestPredicates.PATCH("/{" + FRANCHISE_ID + "}").and(jsonBody()), handler::renameFranchise)
                        .andRoute(RequestPredicates.GET("/{" + FRANCHISE_ID + "}/top-stock-products"),
                                handler::topStockProductPerBranch)
                        .andRoute(RequestPredicates.POST("/{" + FRANCHISE_ID + "}/branches").and(jsonBody()), handler::addBranch)
                        .andRoute(RequestPredicates.PATCH("/{" + FRANCHISE_ID + "}/branches/{" + BRANCH_ID + "}").and(jsonBody()),
                                handler::renameBranch)
                        .andRoute(RequestPredicates.POST("/{" + FRANCHISE_ID + "}/branches/{" + BRANCH_ID + "}/products").and(jsonBody()),
                                handler::addProduct)
                        .andRoute(RequestPredicates.DELETE("/{" + FRANCHISE_ID + "}/branches/{" + BRANCH_ID + "}/products/{" + PRODUCT_ID + "}"),
                                handler::removeProduct)
                        .andRoute(RequestPredicates.PATCH("/{" + FRANCHISE_ID + "}/branches/{" + BRANCH_ID + "}/products/{" + PRODUCT_ID + "}/stock")
                                .and(jsonBody()), handler::updateProductStock)
                        .andRoute(RequestPredicates.PATCH("/{" + FRANCHISE_ID + "}/branches/{" + BRANCH_ID + "}/products/{" + PRODUCT_ID + "}/name")
                                .and(jsonBody()), handler::renameProduct));
    }

    private static RequestPredicate jsonBody() {
        return RequestPredicates.contentType(MediaType.APPLICATION_JSON);
    }
}
