package io.github.leftwilliam.ecommerce.domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record InventoryAssessment(
        Set<String> availableProductIds,
        List<StockAlert> alerts,
        Map<String, Integer> purchaseLimits
) {
}
