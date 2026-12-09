package com.pruebatecnica.franquicias.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pruebatecnica.franquicias.domain.Branch;
import com.pruebatecnica.franquicias.domain.Franchise;
import com.pruebatecnica.franquicias.domain.Product;
import com.pruebatecnica.franquicias.exception.BranchNotFoundException;
import com.pruebatecnica.franquicias.exception.FranchiseNotFoundException;
import com.pruebatecnica.franquicias.exception.ProductNotFoundException;
import com.pruebatecnica.franquicias.repository.FranchiseMongoDao;
import com.pruebatecnica.franquicias.repository.FranchiseRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class FranchiseServiceImplTest {

    private static final String FRANCHISE_ID = "franchise-1";
    private static final String BRANCH_ID = "branch-1";
    private static final String PRODUCT_ID = "product-1";

    @Mock
    private FranchiseRepository franchiseRepository;

    @Mock
    private FranchiseMongoDao franchiseMongoDao;

    @Captor
    private ArgumentCaptor<Branch> branchCaptor;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private FranchiseServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FranchiseServiceImpl(franchiseRepository, franchiseMongoDao);
    }

    // ---------- createFranchise / getFranchise / listFranchises ----------

    @Test
    void createFranchisePersistsANewAggregateWithEmptyBranches() {
        when(franchiseRepository.save(any(Franchise.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.createFranchise("Franquicia X"))
                .assertNext(franchise -> {
                    assertThat(franchise.name()).isEqualTo("Franquicia X");
                    assertThat(franchise.branches()).isEmpty();
                    assertThat(franchise.id()).isNotBlank();
                })
                .verifyComplete();
    }

    @Test
    void getFranchiseReturnsItWhenItExists() {
        Franchise franchise = new Franchise(FRANCHISE_ID, "Franquicia X", List.of());
        when(franchiseRepository.findById(FRANCHISE_ID)).thenReturn(Mono.just(franchise));

        StepVerifier.create(service.getFranchise(FRANCHISE_ID))
                .expectNext(franchise)
                .verifyComplete();
    }

    @Test
    void getFranchiseFailsWithNotFoundWhenMissing() {
        when(franchiseRepository.findById(FRANCHISE_ID)).thenReturn(Mono.empty());

        StepVerifier.create(service.getFranchise(FRANCHISE_ID))
                .verifyError(FranchiseNotFoundException.class);
    }

    @Test
    void listFranchisesReturnsEveryFranchiseFromTheRepository() {
        Franchise f1 = new Franchise("f1", "Uno", List.of());
        Franchise f2 = new Franchise("f2", "Dos", List.of());
        when(franchiseRepository.findAll()).thenReturn(Flux.just(f1, f2));

        StepVerifier.create(service.listFranchises())
                .expectNext(f1, f2)
                .verifyComplete();
    }

    // ---------- addBranch / renameFranchise ----------

    @Test
    void addBranchFailsWithFranchiseNotFoundWhenFranchiseDoesNotExist() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(false));

        StepVerifier.create(service.addBranch(FRANCHISE_ID, "Sucursal Norte"))
                .verifyError(FranchiseNotFoundException.class);
    }

    @Test
    void addBranchBuildsANewBranchWithTheGivenNameAndNoProducts() {
        Franchise updated = new Franchise(FRANCHISE_ID, "Franquicia X", List.of());
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.addBranch(eq(FRANCHISE_ID), branchCaptor.capture())).thenReturn(Mono.just(updated));

        StepVerifier.create(service.addBranch(FRANCHISE_ID, "Sucursal Norte"))
                .expectNext(updated)
                .verifyComplete();

        Branch sentBranch = branchCaptor.getValue();
        assertThat(sentBranch.name()).isEqualTo("Sucursal Norte");
        assertThat(sentBranch.id()).isNotBlank();
        assertThat(sentBranch.products()).isEmpty();
    }

    @Test
    void renameFranchiseFailsWithFranchiseNotFoundWhenMissing() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(false));

        StepVerifier.create(service.renameFranchise(FRANCHISE_ID, "Nuevo nombre"))
                .verifyError(FranchiseNotFoundException.class);
    }

    @Test
    void renameFranchiseDelegatesToDaoWhenFranchiseExists() {
        Franchise updated = new Franchise(FRANCHISE_ID, "Nuevo nombre", List.of());
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.renameFranchise(FRANCHISE_ID, "Nuevo nombre")).thenReturn(Mono.just(updated));

        StepVerifier.create(service.renameFranchise(FRANCHISE_ID, "Nuevo nombre"))
                .expectNext(updated)
                .verifyComplete();
    }

    // ---------- renameBranch ----------

    @Test
    void renameBranchFailsWithBranchNotFoundWhenBranchDoesNotExist() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(false));

        StepVerifier.create(service.renameBranch(FRANCHISE_ID, BRANCH_ID, "Nuevo nombre"))
                .verifyError(BranchNotFoundException.class);
    }

    @Test
    void renameBranchDelegatesToDaoWhenBranchExists() {
        Franchise updated = new Franchise(FRANCHISE_ID, "Franquicia X",
                List.of(new Branch(BRANCH_ID, "Nuevo nombre", List.of())));
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.renameBranch(FRANCHISE_ID, BRANCH_ID, "Nuevo nombre")).thenReturn(Mono.just(updated));

        StepVerifier.create(service.renameBranch(FRANCHISE_ID, BRANCH_ID, "Nuevo nombre"))
                .expectNext(updated)
                .verifyComplete();
    }

    @Test
    void renameBranchFailsWithBranchNotFoundWhenDaoFindsNoMatchDueToARace() {
        // El branch pasa la validacion previa (requireBranchExists) pero la
        // mutacion atomica no encuentra nada que modificar (p. ej. porque fue
        // eliminado entre la validacion y el findAndModify): el DAO devuelve
        // Mono vacio, y el servicio debe traducir eso a un 404 explicito en
        // vez de dejar pasar el vacio silenciosamente.
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.renameBranch(FRANCHISE_ID, BRANCH_ID, "Nuevo nombre")).thenReturn(Mono.empty());

        StepVerifier.create(service.renameBranch(FRANCHISE_ID, BRANCH_ID, "Nuevo nombre"))
                .verifyError(BranchNotFoundException.class);
    }

    // ---------- addProduct ----------

    @Test
    void addProductFailsWithBranchNotFoundWhenBranchDoesNotExist() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(false));

        StepVerifier.create(service.addProduct(FRANCHISE_ID, BRANCH_ID, "Camiseta", 10))
                .verifyError(BranchNotFoundException.class);
    }

    @Test
    void addProductBuildsANewProductWithTheGivenNameAndStock() {
        Franchise updated = new Franchise(FRANCHISE_ID, "Franquicia X", List.of());
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.addProduct(eq(FRANCHISE_ID), eq(BRANCH_ID), productCaptor.capture()))
                .thenReturn(Mono.just(updated));

        StepVerifier.create(service.addProduct(FRANCHISE_ID, BRANCH_ID, "Camiseta", 10))
                .expectNext(updated)
                .verifyComplete();

        Product sentProduct = productCaptor.getValue();
        assertThat(sentProduct.name()).isEqualTo("Camiseta");
        assertThat(sentProduct.stock()).isEqualTo(10);
        assertThat(sentProduct.id()).isNotBlank();
    }

    @Test
    void addProductFailsWithBranchNotFoundWhenDaoFindsNoMatchDueToARace() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.addProduct(eq(FRANCHISE_ID), eq(BRANCH_ID), any(Product.class)))
                .thenReturn(Mono.empty());

        StepVerifier.create(service.addProduct(FRANCHISE_ID, BRANCH_ID, "Camiseta", 10))
                .verifyError(BranchNotFoundException.class);
    }

    // ---------- removeProduct ----------

    @Test
    void removeProductFailsWithProductNotFoundWhenProductDoesNotExist() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(false));

        StepVerifier.create(service.removeProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID))
                .verifyError(ProductNotFoundException.class);
    }

    @Test
    void removeProductDelegatesToDaoWithTheExactIdsWhenProductExists() {
        Franchise updated = new Franchise(FRANCHISE_ID, "Franquicia X",
                List.of(new Branch(BRANCH_ID, "Sucursal Norte", List.of())));
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.removeProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(updated));

        StepVerifier.create(service.removeProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID))
                .expectNext(updated)
                .verifyComplete();

        verify(franchiseMongoDao).removeProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID);
    }

    @Test
    void removeProductFailsWithProductNotFoundWhenDaoFindsNoMatchDueToARace() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.removeProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.empty());

        StepVerifier.create(service.removeProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID))
                .verifyError(ProductNotFoundException.class);
    }

    // ---------- updateProductStock ----------

    @Test
    void updateProductStockFailsWithProductNotFoundWhenProductDoesNotExist() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(false));

        StepVerifier.create(service.updateProductStock(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, 99))
                .verifyError(ProductNotFoundException.class);
    }

    @Test
    void updateProductStockDelegatesToDaoWhenProductExists() {
        Franchise updated = new Franchise(FRANCHISE_ID, "Franquicia X",
                List.of(new Branch(BRANCH_ID, "Sucursal Norte", List.of(new Product(PRODUCT_ID, "Camiseta", 99)))));
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.updateProductStock(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, 99)).thenReturn(Mono.just(updated));

        StepVerifier.create(service.updateProductStock(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, 99))
                .expectNext(updated)
                .verifyComplete();

        verify(franchiseMongoDao).updateProductStock(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, 99);
    }

    @Test
    void updateProductStockFailsWithProductNotFoundWhenDaoFindsNoMatchDueToARace() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.updateProductStock(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, 99)).thenReturn(Mono.empty());

        StepVerifier.create(service.updateProductStock(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, 99))
                .verifyError(ProductNotFoundException.class);
    }

    // ---------- renameProduct ----------

    @Test
    void renameProductFailsWithProductNotFoundWhenProductDoesNotExist() {
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(false));

        StepVerifier.create(service.renameProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, "Nuevo nombre"))
                .verifyError(ProductNotFoundException.class);
    }

    @Test
    void renameProductDelegatesToDaoWhenProductExists() {
        Franchise updated = new Franchise(FRANCHISE_ID, "Franquicia X",
                List.of(new Branch(BRANCH_ID, "Sucursal Norte", List.of(new Product(PRODUCT_ID, "Nuevo nombre", 10)))));
        when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.branchExists(FRANCHISE_ID, BRANCH_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.productExists(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID)).thenReturn(Mono.just(true));
        when(franchiseMongoDao.renameProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, "Nuevo nombre")).thenReturn(Mono.just(updated));

        StepVerifier.create(service.renameProduct(FRANCHISE_ID, BRANCH_ID, PRODUCT_ID, "Nuevo nombre"))
                .expectNext(updated)
                .verifyComplete();
    }

    // ---------- topStockProductPerBranch ----------

    @Test
    void topStockProductPerBranchFailsWithFranchiseNotFoundWhenMissing() {
        when(franchiseRepository.findById(FRANCHISE_ID)).thenReturn(Mono.empty());

        StepVerifier.create(service.topStockProductPerBranch(FRANCHISE_ID))
                .verifyError(FranchiseNotFoundException.class);
    }

    @Test
    void topStockProductPerBranchReturnsOneEntryPerBranch() {
        Franchise franchise = new Franchise(FRANCHISE_ID, "Franquicia X", List.of(
                new Branch(BRANCH_ID, "Sucursal Norte", List.of(
                        new Product("p1", "Camiseta", 5),
                        new Product("p2", "Pantalon", 50)))));
        when(franchiseRepository.findById(FRANCHISE_ID)).thenReturn(Mono.just(franchise));

        StepVerifier.create(service.topStockProductPerBranch(FRANCHISE_ID))
                .assertNext(top -> {
                    assertThat(top.branchId()).isEqualTo(BRANCH_ID);
                    assertThat(top.branchName()).isEqualTo("Sucursal Norte");
                    assertThat(top.product().name()).isEqualTo("Pantalon");
                    assertThat(top.product().stock()).isEqualTo(50);
                })
                .verifyComplete();
    }
}
