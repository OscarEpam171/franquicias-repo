package com.pruebatecnica.franquicias.dto.response;

import com.pruebatecnica.franquicias.domain.Branch;
import java.util.List;

public record BranchResponse(String id, String name, List<ProductResponse> products) {

    public static BranchResponse from(Branch branch) {
        List<ProductResponse> products = branch.products().stream()
                .map(ProductResponse::from)
                .toList();
        return new BranchResponse(branch.id(), branch.name(), products);
    }
}
