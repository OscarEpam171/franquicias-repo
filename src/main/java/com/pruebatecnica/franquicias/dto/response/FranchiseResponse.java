package com.pruebatecnica.franquicias.dto.response;

import com.pruebatecnica.franquicias.domain.Franchise;
import java.util.List;

public record FranchiseResponse(String id, String name, List<BranchResponse> branches) {

    public static FranchiseResponse from(Franchise franchise) {
        List<BranchResponse> branches = franchise.branches() == null
                ? List.of()
                : franchise.branches().stream().map(BranchResponse::from).toList();
        return new FranchiseResponse(franchise.id(), franchise.name(), branches);
    }
}
