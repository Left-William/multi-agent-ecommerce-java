package io.github.leftwilliam.ecommerce.domain;

import java.math.BigDecimal;
import java.util.List;

public record Product(
        String productId,
        String name,
        String category,
        BigDecimal price,
        String brand,
        String sellerId,
        int stock,
        List<String> tags,
        double popularity,
        double recommendationScore
) {

    public Product withRecommendationScore(double score) {
        return new Product(productId, name, category, price, brand, sellerId, stock, tags, popularity, score);
    }
}
