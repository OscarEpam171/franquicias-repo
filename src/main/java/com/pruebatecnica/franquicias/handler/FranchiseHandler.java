package com.pruebatecnica.franquicias.handler;

import com.pruebatecnica.franquicias.dto.request.CreateBranchRequest;
import com.pruebatecnica.franquicias.dto.request.CreateFranchiseRequest;
import com.pruebatecnica.franquicias.dto.request.CreateProductRequest;
import com.pruebatecnica.franquicias.dto.request.UpdateNameRequest;
import com.pruebatecnica.franquicias.dto.request.UpdateStockRequest;
import com.pruebatecnica.franquicias.dto.response.BranchResponse;
import com.pruebatecnica.franquicias.dto.response.BranchTopProductResponse;
import com.pruebatecnica.franquicias.dto.response.FranchiseResponse;
import com.pruebatecnica.franquicias.dto.response.ProductResponse;
import com.pruebatecnica.franquicias.exception.RequestValidationException;
import com.pruebatecnica.franquicias.service.FranchiseService;
import com.pruebatecnica.franquicias.validation.RequestValidator;
import java.net.URI;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

/**
 * Handlers funcionales (estilo {@code HandlerFunction}) de todas las
 * operaciones expuestas sobre franquicias, sucursales y productos. Cada
 * metodo es una transformacion pura de un {@link ServerRequest} a un
 * {@code Mono<ServerResponse>}; no hay estado mutable ni anotaciones
 * {@code @RequestMapping} de por medio (ver {@code RouterConfig}).
 */
@Component
public class FranchiseHandler {

    private final FranchiseService franchiseService;
    private final RequestValidator requestValidator;

    public FranchiseHandler(FranchiseService franchiseService, RequestValidator requestValidator) {
        this.franchiseService = franchiseService;
        this.requestValidator = requestValidator;
    }

    public Mono<ServerResponse> listFranchises(ServerRequest request) {
        return ServerResponse.ok()
                .body(franchiseService.listFranchises().map(FranchiseResponse::from), FranchiseResponse.class);
    }

    public Mono<ServerResponse> createFranchise(ServerRequest request) {
        return readBody(request, CreateFranchiseRequest.class)
                .flatMap(requestValidator::validate)
                .flatMap(body -> franchiseService.createFranchise(body.name()))
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.created(createdUri(request, response.id())).bodyValue(response));
    }

    public Mono<ServerResponse> getFranchise(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        return franchiseService.getFranchise(franchiseId)
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }

    public Mono<ServerResponse> renameFranchise(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        return readBody(request, UpdateNameRequest.class)
                .flatMap(requestValidator::validate)
                .flatMap(body -> franchiseService.renameFranchise(franchiseId, body.name()))
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }

    public Mono<ServerResponse> addBranch(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        return readBody(request, CreateBranchRequest.class)
                .flatMap(requestValidator::validate)
                .flatMap(body -> franchiseService.addBranch(franchiseId, body.name()))
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.created(createdUri(request, lastBranchId(response))).bodyValue(response));
    }

    public Mono<ServerResponse> renameBranch(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        String branchId = request.pathVariable("branchId");
        return readBody(request, UpdateNameRequest.class)
                .flatMap(requestValidator::validate)
                .flatMap(body -> franchiseService.renameBranch(franchiseId, branchId, body.name()))
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }

    public Mono<ServerResponse> addProduct(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        String branchId = request.pathVariable("branchId");
        return readBody(request, CreateProductRequest.class)
                .flatMap(requestValidator::validate)
                .flatMap(body -> franchiseService.addProduct(franchiseId, branchId, body.name(), body.stock()))
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.created(createdUri(request, lastProductId(response, branchId))).bodyValue(response));
    }

    public Mono<ServerResponse> removeProduct(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        String branchId = request.pathVariable("branchId");
        String productId = request.pathVariable("productId");
        return franchiseService.removeProduct(franchiseId, branchId, productId)
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }

    public Mono<ServerResponse> updateProductStock(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        String branchId = request.pathVariable("branchId");
        String productId = request.pathVariable("productId");
        return readBody(request, UpdateStockRequest.class)
                .flatMap(requestValidator::validate)
                .flatMap(body -> franchiseService.updateProductStock(franchiseId, branchId, productId, body.stock()))
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }

    public Mono<ServerResponse> renameProduct(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        String branchId = request.pathVariable("branchId");
        String productId = request.pathVariable("productId");
        return readBody(request, UpdateNameRequest.class)
                .flatMap(requestValidator::validate)
                .flatMap(body -> franchiseService.renameProduct(franchiseId, branchId, productId, body.name()))
                .map(FranchiseResponse::from)
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }

    public Mono<ServerResponse> topStockProductPerBranch(ServerRequest request) {
        String franchiseId = request.pathVariable("franchiseId");
        return ServerResponse.ok().body(
                franchiseService.topStockProductPerBranch(franchiseId)
                        .map(top -> new BranchTopProductResponse(
                                top.branchId(),
                                top.branchName(),
                                ProductResponse.from(top.product()))),
                BranchTopProductResponse.class);
    }

    /**
     * {@code ServerRequest.bodyToMono} completa un {@code Mono} vacio (sin
     * error) cuando la peticion no trae cuerpo, en vez de fallar. Sin este
     * guard, un POST/PATCH sin body se "cuela" silenciosamente por todos los
     * flatMap de la cadena (la validacion y la llamada al servicio nunca se
     * ejecutan) y WebFlux responde 200 OK con body nulo, dando una falsa
     * señal de exito aunque no se haya mutado nada.
     */
    private static <T> Mono<T> readBody(ServerRequest request, Class<T> bodyType) {
        return request.bodyToMono(bodyType)
                .switchIfEmpty(Mono.error(
                        new RequestValidationException(List.of("El cuerpo de la solicitud es obligatorio"))));
    }

    /** URI del recurso recien creado, relativa a la ruta de la peticion POST actual. */
    private static URI createdUri(ServerRequest request, String newResourceId) {
        return request.uriBuilder().path("/{id}").build(newResourceId);
    }

    /** $push siempre agrega al final del arreglo, por lo que la ultima sucursal es la recien creada. */
    private static String lastBranchId(FranchiseResponse response) {
        List<BranchResponse> branches = response.branches();
        return branches.get(branches.size() - 1).id();
    }

    /** Analogo a {@link #lastBranchId}, pero dentro de la lista de productos de la sucursal indicada. */
    private static String lastProductId(FranchiseResponse response, String branchId) {
        List<ProductResponse> products = response.branches().stream()
                .filter(branch -> branch.id().equals(branchId))
                .findFirst()
                .orElseThrow()
                .products();
        return products.get(products.size() - 1).id();
    }
}
