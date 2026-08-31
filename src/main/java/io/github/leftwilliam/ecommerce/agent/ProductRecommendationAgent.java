package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.catalog.ProductCatalog;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.RecommendationStrategy;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ProductRecommendationAgent
        implements Agent<ProductRecommendationAgent.Input, List<Product>> {

    private final ProductCatalog catalog;

    public ProductRecommendationAgent(ProductCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public String name() {
        return "product-recommendation";
    }

    @Override
    public List<Product> execute(Input input) {
        List<Product> ranked = catalog.findAll().stream()
                .map(product -> product.withRecommendationScore(score(product, input)))
                .sorted(Comparator.comparingDouble(Product::recommendationScore).reversed())
                .toList();
        return diversify(ranked, input.limit());
    }

    @Override
    public List<Product> fallback(Input input, Throwable cause) {
        return catalog.findAll().stream()
                .sorted(Comparator.comparingDouble(Product::popularity).reversed())
                .limit(input.limit())
                .toList();
    }

    @Override
    public double confidence() {
        return 0.84;
    }

    private double score(Product product, Input input) {
        UserProfile profile = input.profile();
        boolean categoryMatch = profile.preferredCategories().contains(product.category());
        boolean inBudget = withinBudget(product.price(), profile);

        double categoryWeight = input.strategy() == RecommendationStrategy.PERSONALIZED ? 0.55 : 0.35;
        double popularityWeight = input.strategy() == RecommendationStrategy.PERSONALIZED ? 0.25 : 0.45;
        double score = (categoryMatch ? categoryWeight : 0.0)
                + (inBudget ? 0.20 : 0.0)
                + product.popularity() * popularityWeight;
        return Math.round(score * 10_000.0) / 10_000.0;
    }

    private boolean withinBudget(BigDecimal price, UserProfile profile) {
        return price.compareTo(profile.minimumPrice()) >= 0 && price.compareTo(profile.maximumPrice()) <= 0;
    }

    private List<Product> diversify(List<Product> ranked, int limit) {
        List<Product> result = new ArrayList<>();
        Map<String, Integer> brandCounts = new HashMap<>();
        for (Product product : ranked) {
            if (brandCounts.getOrDefault(product.brand(), 0) >= 2) {
                continue;
            }
            result.add(product);
            brandCounts.merge(product.brand(), 1, Integer::sum);
            if (result.size() == limit) {
                break;
            }
        }
        return List.copyOf(result);
    }

    public record Input(UserProfile profile, int limit, RecommendationStrategy strategy) {
    }
}
