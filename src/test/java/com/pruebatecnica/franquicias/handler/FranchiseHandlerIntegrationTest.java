package com.pruebatecnica.franquicias.handler;

import static org.assertj.core.api.Assertions.assertThat;

import com.pruebatecnica.franquicias.dto.request.CreateBranchRequest;
import com.pruebatecnica.franquicias.dto.request.CreateFranchiseRequest;
import com.pruebatecnica.franquicias.dto.request.CreateProductRequest;
import com.pruebatecnica.franquicias.dto.request.UpdateNameRequest;
import com.pruebatecnica.franquicias.dto.request.UpdateStockRequest;
import com.pruebatecnica.franquicias.dto.response.BranchResponse;
import com.pruebatecnica.franquicias.dto.response.BranchTopProductResponse;
import com.pruebatecnica.franquicias.dto.response.ErrorResponse;
import com.pruebatecnica.franquicias.dto.response.FranchiseResponse;
import com.pruebatecnica.franquicias.dto.response.ProductResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Prueba de integracion de extremo a extremo: levanta el contexto completo
 * de Spring (rutas funcionales + handlers + servicio + MongoDB embebido via
 * Flapdoodle, ver {@code src/test/resources/application.yml}) y ejerce el
 * flujo completo de negocio a traves de peticiones HTTP reales.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class FranchiseHandlerIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void fullLifecycleOfAFranchiseBranchAndProduct() {
        String franchiseId = createFranchise("Franquicia Integracion");

        var branchExchange = webTestClient.post()
                .uri("/api/v1/franchises/{id}/branches", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateBranchRequest("Sucursal Norte"))
                .exchange()
                .expectStatus().isCreated();
        branchExchange.expectHeader().exists("Location");
        String branchId = branchExchange.expectBody(FranchiseResponse.class)
                .returnResult()
                .getResponseBody()
                .branches().get(0).id();

        createProduct(franchiseId, branchId, "Camiseta", 10);
        createProduct(franchiseId, branchId, "Pantalon", 50);

        List<BranchTopProductResponse> topProducts = webTestClient.get()
                .uri("/api/v1/franchises/{id}/top-stock-products", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(BranchTopProductResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(topProducts).hasSize(1);
        assertThat(topProducts.get(0).branchName()).isEqualTo("Sucursal Norte");
        assertThat(topProducts.get(0).product().name()).isEqualTo("Pantalon");
        assertThat(topProducts.get(0).product().stock()).isEqualTo(50);

        String pantalonId = topProducts.get(0).product().id();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}/stock", franchiseId, branchId, pantalonId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateStockRequest(100))
                .exchange()
                .expectStatus().isOk();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}/name", franchiseId, branchId, pantalonId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateNameRequest("Pantalon Premium"))
                .exchange()
                .expectStatus().isOk();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}", franchiseId, branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateNameRequest("Sucursal Centro"))
                .exchange()
                .expectStatus().isOk();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateNameRequest("Franquicia Renombrada"))
                .exchange()
                .expectStatus().isOk();

        FranchiseResponse finalState = webTestClient.get()
                .uri("/api/v1/franchises/{id}", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(FranchiseResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(finalState.name()).isEqualTo("Franquicia Renombrada");
        BranchResponse branch = finalState.branches().get(0);
        assertThat(branch.name()).isEqualTo("Sucursal Centro");
        ProductResponse renamedProduct = branch.products().stream()
                .filter(p -> p.id().equals(pantalonId)).findFirst().orElseThrow();
        assertThat(renamedProduct.name()).isEqualTo("Pantalon Premium");
        assertThat(renamedProduct.stock()).isEqualTo(100);

        webTestClient.delete()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}", franchiseId, branchId, pantalonId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(FranchiseResponse.class)
                .consumeWith(result -> {
                    List<ProductResponse> remaining = result.getResponseBody().branches().get(0).products();
                    assertThat(remaining).extracting(ProductResponse::name).containsExactly("Camiseta");
                });
    }

    @Test
    void creatingAFranchiseWithBlankNameReturnsBadRequest() {
        webTestClient.post()
                .uri("/api/v1/franchises")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateFranchiseRequest("   "))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @ParameterizedTest
    @ValueSource(strings = {"branch", "product", "rename"})
    void blankNameOnAnyWriteEndpointReturnsBadRequest(String target) {
        String franchiseId = createFranchise("Franquicia Blank");
        switch (target) {
            case "branch" -> webTestClient.post()
                    .uri("/api/v1/franchises/{id}/branches", franchiseId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(new CreateBranchRequest("   "))
                    .exchange()
                    .expectStatus().isBadRequest();
            case "product" -> {
                String branchId = createBranch(franchiseId, "Sucursal");
                webTestClient.post()
                        .uri("/api/v1/franchises/{fid}/branches/{bid}/products", franchiseId, branchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(new CreateProductRequest("   ", 1))
                        .exchange()
                        .expectStatus().isBadRequest();
            }
            case "rename" -> webTestClient.patch()
                    .uri("/api/v1/franchises/{id}", franchiseId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(new UpdateNameRequest(""))
                    .exchange()
                    .expectStatus().isBadRequest();
            default -> throw new IllegalArgumentException(target);
        }
    }

    @Test
    void negativeStockOnProductCreationReturnsBadRequest() {
        String franchiseId = createFranchise("Franquicia Stock Negativo");
        String branchId = createBranch(franchiseId, "Sucursal");

        webTestClient.post()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products", franchiseId, branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateProductRequest("Camiseta", -5))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void negativeStockOnStockUpdateReturnsBadRequest() {
        String franchiseId = createFranchise("Franquicia Stock Negativo 2");
        String branchId = createBranch(franchiseId, "Sucursal");
        String productId = createProduct(franchiseId, branchId, "Camiseta", 10);

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}/stock", franchiseId, branchId, productId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateStockRequest(-1))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void nullStockOnProductCreationReturnsBadRequest() {
        String franchiseId = createFranchise("Franquicia Stock Nulo");
        String branchId = createBranch(franchiseId, "Sucursal");

        webTestClient.post()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products", franchiseId, branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Camiseta\"}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void requestWithoutBodyReturnsBadRequestInsteadOfSilentSuccess() {
        // Regresion: bodyToMono completa un Mono vacio (sin error) cuando no
        // hay body, por lo que sin el guard explicito del handler la
        // peticion devolveria 200 con body nulo sin crear nada.
        webTestClient.post()
                .uri("/api/v1/franchises")
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest();

        String franchiseId = createFranchise("Franquicia Sin Cambios");
        webTestClient.patch()
                .uri("/api/v1/franchises/{id}", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest();

        webTestClient.get()
                .uri("/api/v1/franchises/{id}", franchiseId)
                .exchange()
                .expectBody(FranchiseResponse.class)
                .consumeWith(result -> assertThat(result.getResponseBody().name()).isEqualTo("Franquicia Sin Cambios"));
    }

    @Test
    void unmatchedRouteReturnsAClientErrorInsteadOfFiveHundred() {
        // Regresion: antes de reconocer ErrorResponseException, cualquier
        // peticion que no calzara con ninguna ruta funcional (verbo no
        // soportado, Content-Type incorrecto, ruta inexistente) devolvia 500.
        webTestClient.method(HttpMethod.PUT)
                .uri("/api/v1/franchises/does-not-exist")
                .exchange()
                .expectStatus().is4xxClientError();

        webTestClient.get()
                .uri("/api/v1/this-route-does-not-exist")
                .exchange()
                .expectStatus().is4xxClientError();

        webTestClient.post()
                .uri("/api/v1/franchises")
                .contentType(MediaType.TEXT_PLAIN)
                .bodyValue("not json")
                .exchange()
                .expectStatus().is4xxClientError();
    }

    @Test
    void operatingOnAnUnknownFranchiseReturnsNotFoundWithABusinessErrorBody() {
        webTestClient.get()
                .uri("/api/v1/franchises/{id}", "does-not-exist")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody(ErrorResponse.class)
                .consumeWith(result -> {
                    ErrorResponse body = result.getResponseBody();
                    assertThat(body.status()).isEqualTo(404);
                    assertThat(body.message()).contains("does-not-exist");
                    assertThat(body.path()).isEqualTo("/api/v1/franchises/does-not-exist");
                });
    }

    @Test
    void addBranchOnUnknownFranchiseReturnsNotFound() {
        webTestClient.post()
                .uri("/api/v1/franchises/{id}/branches", "does-not-exist")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateBranchRequest("Sucursal"))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void mutatingAnUnknownBranchOrProductReturnsNotFound() {
        String franchiseId = createFranchise("Franquicia Not Found Mutations");
        String realBranchId = createBranch(franchiseId, "Sucursal Real");
        String realProductId = createProduct(franchiseId, realBranchId, "Producto Real", 5);
        String fakeId = "does-not-exist";

        webTestClient.post()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products", franchiseId, fakeId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateProductRequest("Camiseta", 1))
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}", franchiseId, fakeId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateNameRequest("Nuevo nombre"))
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}/stock", franchiseId, realBranchId, fakeId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateStockRequest(10))
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}/name", franchiseId, realBranchId, fakeId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateNameRequest("Nuevo nombre"))
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.delete()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}", franchiseId, realBranchId, fakeId)
                .exchange()
                .expectStatus().isNotFound();

        // Verificacion de aislamiento entre padres: un branchId/productId
        // validos pero de OTRA franquicia no deben poder usarse para mutar
        // esta franquicia.
        String otherFranchiseId = createFranchise("Otra Franquicia");
        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}", otherFranchiseId, realBranchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateNameRequest("Intento cruzado"))
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.patch()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products/{pid}/stock", franchiseId, realBranchId, realProductId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UpdateStockRequest(999))
                .exchange()
                .expectStatus().isOk();
    }

    private String createFranchise(String name) {
        return webTestClient.post()
                .uri("/api/v1/franchises")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateFranchiseRequest(name))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(FranchiseResponse.class)
                .returnResult()
                .getResponseBody()
                .id();
    }

    private String createBranch(String franchiseId, String name) {
        return webTestClient.post()
                .uri("/api/v1/franchises/{id}/branches", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateBranchRequest(name))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(FranchiseResponse.class)
                .returnResult()
                .getResponseBody()
                .branches().get(0).id();
    }

    private String createProduct(String franchiseId, String branchId, String name, int stock) {
        return webTestClient.post()
                .uri("/api/v1/franchises/{fid}/branches/{bid}/products", franchiseId, branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateProductRequest(name, stock))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(FranchiseResponse.class)
                .returnResult()
                .getResponseBody()
                .branches().stream()
                .filter(b -> b.id().equals(branchId))
                .findFirst().orElseThrow()
                .products().stream()
                .filter(p -> p.name().equals(name))
                .reduce((first, second) -> second)
                .orElseThrow()
                .id();
    }
}
