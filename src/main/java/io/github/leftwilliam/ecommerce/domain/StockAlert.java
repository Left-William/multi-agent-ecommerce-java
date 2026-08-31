package io.github.leftwilliam.ecommerce.domain;

public record StockAlert(
        String productId,
        String productName,
        int currentStock,
        StockLevel level,
        String action
) {
}
