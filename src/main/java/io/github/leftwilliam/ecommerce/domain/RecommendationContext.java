package io.github.leftwilliam.ecommerce.domain;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record RecommendationContext(
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> recentViews,
        @DecimalMin("0.0") BigDecimal averageOrderAmount,
        @Min(0) Integer purchaseCountLast30Days,
        @Min(0) Integer lastPurchaseDays
) {

    public static RecommendationContext empty() {
        return new RecommendationContext(List.of(), BigDecimal.ZERO, 0, 90);
    }

    public List<String> resolvedRecentViews() {
        return recentViews == null ? List.of() : List.copyOf(recentViews);
    }

    public BigDecimal resolvedAverageOrderAmount() {
        return averageOrderAmount == null ? BigDecimal.ZERO : averageOrderAmount;
    }

    public int resolvedPurchaseCountLast30Days() {
        return purchaseCountLast30Days == null ? 0 : purchaseCountLast30Days;
    }

    public int resolvedLastPurchaseDays() {
        return lastPurchaseDays == null ? 90 : lastPurchaseDays;
    }
}
