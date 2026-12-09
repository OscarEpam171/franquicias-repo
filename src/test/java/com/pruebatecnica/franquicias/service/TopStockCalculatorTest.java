package com.pruebatecnica.franquicias.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pruebatecnica.franquicias.domain.Branch;
import com.pruebatecnica.franquicias.domain.BranchTopProduct;
import com.pruebatecnica.franquicias.domain.Franchise;
import com.pruebatecnica.franquicias.domain.Product;
import java.util.List;
import org.junit.jupiter.api.Test;

class TopStockCalculatorTest {

    @Test
    void returnsTheHighestStockProductForEachBranch() {
        Branch branchA = new Branch("branch-a", "Sucursal Norte", List.of(
                new Product("p1", "Camiseta", 10),
                new Product("p2", "Pantalon", 25),
                new Product("p3", "Gorra", 5)));
        Branch branchB = new Branch("branch-b", "Sucursal Sur", List.of(
                new Product("p4", "Zapatos", 40)));
        Franchise franchise = new Franchise("f1", "Mi Franquicia", List.of(branchA, branchB));

        List<BranchTopProduct> result = TopStockCalculator.topProductPerBranch(franchise);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(BranchTopProduct::branchId).containsExactly("branch-a", "branch-b");
        assertThat(result.get(0).product().name()).isEqualTo("Pantalon");
        assertThat(result.get(0).product().stock()).isEqualTo(25);
        assertThat(result.get(1).product().name()).isEqualTo("Zapatos");
    }

    @Test
    void skipsBranchesWithoutProducts() {
        Branch emptyBranch = new Branch("branch-empty", "Sin productos", List.of());
        Franchise franchise = new Franchise("f1", "Mi Franquicia", List.of(emptyBranch));

        List<BranchTopProduct> result = TopStockCalculator.topProductPerBranch(franchise);

        assertThat(result).isEmpty();
    }

    @Test
    void returnsEmptyListWhenFranchiseHasNoBranches() {
        Franchise franchise = new Franchise("f1", "Mi Franquicia", List.of());

        assertThat(TopStockCalculator.topProductPerBranch(franchise)).isEmpty();
    }
}
