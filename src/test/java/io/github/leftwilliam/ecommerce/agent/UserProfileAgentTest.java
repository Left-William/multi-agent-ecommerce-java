package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.domain.RecommendationContext;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserProfileAgentTest {

    private final UserProfileAgent agent = new UserProfileAgent();

    @Test
    void derivesProfileFromRequestContext() {
        RecommendationContext context = new RecommendationContext(
                List.of("手机", "耳机", "手机"), new BigDecimal("1000"), 5, 5);

        UserProfile profile = agent.execute(new UserProfileAgent.Input("user-1", context));

        assertThat(profile.preferredCategories()).containsExactlyInAnyOrder("手机", "耳机");
        assertThat(profile.segments()).contains("active");
        assertThat(profile.maximumPrice()).isEqualByComparingTo("8000.00");
        assertThat(profile.rfmScore()).isBetween(0.0, 1.0);
    }
}
