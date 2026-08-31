package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.catalog.InMemoryProductCatalog;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.RecommendationStrategy;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProductRecommendationAgentTest {

    private final ProductRecommendationAgent agent =
            new ProductRecommendationAgent(new InMemoryProductCatalog());

    @Test
    void personalizedStrategyPrioritizesPreferredCategory() {
        UserProfile profile = new UserProfile(
                "user-1", Set.of("active"), Set.of("手机"),
                BigDecimal.ZERO, new BigDecimal("10000"), 0.7);

        List<Product> products = agent.execute(new ProductRecommendationAgent.Input(
                profile, 4, RecommendationStrategy.PERSONALIZED));

        assertThat(products).hasSize(4);
        assertThat(products.get(0).category()).isEqualTo("手机");
        assertThat(products).extracting(Product::brand).filteredOn("Apple"::equals).hasSizeLessThanOrEqualTo(2);
    }
}
