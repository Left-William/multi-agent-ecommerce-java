package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.domain.InventoryAssessment;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.StockAlert;
import io.github.leftwilliam.ecommerce.domain.StockLevel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class InventoryAgent implements Agent<InventoryAgent.Input, InventoryAssessment> {

    private static final int CRITICAL_STOCK = 50;
    private static final int LOW_STOCK = 100;

    @Override
    public String name() {
        return "inventory";
    }

    @Override
    public InventoryAssessment execute(Input input) {
        Set<String> availableIds = new LinkedHashSet<>();
        List<StockAlert> alerts = new ArrayList<>();
        Map<String, Integer> purchaseLimits = new LinkedHashMap<>();

        for (Product product : input.products()) {
            if (product.stock() <= 0) {
                continue;
            }
            availableIds.add(product.productId());
            if (product.stock() <= CRITICAL_STOCK) {
                alerts.add(new StockAlert(product.productId(), product.name(), product.stock(),
                        StockLevel.CRITICAL, "urgent_restock"));
                purchaseLimits.put(product.productId(), 1);
            } else if (product.stock() <= LOW_STOCK) {
                alerts.add(new StockAlert(product.productId(), product.name(), product.stock(),
                        StockLevel.WARNING, "plan_restock"));
                purchaseLimits.put(product.productId(), 2);
            }
        }
        return new InventoryAssessment(Set.copyOf(availableIds), List.copyOf(alerts), Map.copyOf(purchaseLimits));
    }

    @Override
    public InventoryAssessment fallback(Input input, Throwable cause) {
        Set<String> assumedAvailable = input.products().stream()
                .map(Product::productId)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        return new InventoryAssessment(assumedAvailable, List.of(), Map.of());
    }

    @Override
    public double confidence() {
        return 0.96;
    }

    public record Input(List<Product> products) {
    }
}
