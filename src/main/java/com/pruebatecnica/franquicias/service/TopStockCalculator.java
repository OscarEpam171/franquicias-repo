package com.pruebatecnica.franquicias.service;

import com.pruebatecnica.franquicias.domain.Branch;
import com.pruebatecnica.franquicias.domain.BranchTopProduct;
import com.pruebatecnica.franquicias.domain.Franchise;
import com.pruebatecnica.franquicias.domain.Product;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Funcion pura (sin estado, sin efectos secundarios) que calcula, para cada
 * sucursal de una franquicia, el producto con mayor stock. Al no depender de
 * Spring ni de MongoDB se puede probar de forma trivial con JUnit puro.
 */
public final class TopStockCalculator {

    private TopStockCalculator() {
    }

    public static List<BranchTopProduct> topProductPerBranch(Franchise franchise) {
        if (franchise.branches() == null) {
            return List.of();
        }
        return franchise.branches().stream()
                .flatMap(branch -> topProductForBranch(branch).stream())
                .toList();
    }

    private static Optional<BranchTopProduct> topProductForBranch(Branch branch) {
        if (branch.products() == null) {
            return Optional.empty();
        }
        return branch.products().stream()
                .max(Comparator.comparingInt(Product::stock))
                .map(product -> new BranchTopProduct(branch.id(), branch.name(), product));
    }
}
