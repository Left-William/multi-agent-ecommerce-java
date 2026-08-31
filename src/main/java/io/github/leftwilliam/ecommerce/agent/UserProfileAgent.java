package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.domain.RecommendationContext;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.Set;

@Component
public class UserProfileAgent implements Agent<UserProfileAgent.Input, UserProfile> {

    private static final BigDecimal DEFAULT_MAXIMUM_PRICE = new BigDecimal("10000");

    @Override
    public String name() {
        return "user-profile";
    }

    @Override
    public UserProfile execute(Input input) {
        RecommendationContext context = input.context();
        Set<String> categories = new LinkedHashSet<>(context.resolvedRecentViews());
        BigDecimal averageOrderAmount = context.resolvedAverageOrderAmount();

        double recency = 1.0 - Math.min(context.resolvedLastPurchaseDays(), 90) / 90.0;
        double frequency = Math.min(context.resolvedPurchaseCountLast30Days() / 10.0, 1.0);
        double monetary = Math.min(averageOrderAmount.doubleValue() / 2_000.0, 1.0);
        double rfmScore = round(recency * 0.3 + frequency * 0.3 + monetary * 0.4);

        Set<String> segments = segments(context, rfmScore);
        BigDecimal maximumPrice = averageOrderAmount.signum() == 0
                ? DEFAULT_MAXIMUM_PRICE
                : averageOrderAmount.multiply(new BigDecimal("8")).max(new BigDecimal("500"));

        return new UserProfile(
                input.userId(),
                Set.copyOf(segments),
                Set.copyOf(categories),
                BigDecimal.ZERO,
                maximumPrice.setScale(2, RoundingMode.HALF_UP),
                rfmScore);
    }

    @Override
    public UserProfile fallback(Input input, Throwable cause) {
        return new UserProfile(
                input.userId(), Set.of("active"), Set.of(), BigDecimal.ZERO, DEFAULT_MAXIMUM_PRICE, 0.5);
    }

    @Override
    public double confidence() {
        return 0.88;
    }

    private Set<String> segments(RecommendationContext context, double rfmScore) {
        Set<String> segments = new LinkedHashSet<>();
        if (context.resolvedPurchaseCountLast30Days() == 0) {
            segments.add("new_user");
        }
        if (rfmScore >= 0.65) {
            segments.add("high_value");
        }
        if (context.resolvedAverageOrderAmount().compareTo(new BigDecimal("500")) < 0) {
            segments.add("price_sensitive");
        }
        segments.add(context.resolvedLastPurchaseDays() > 60 ? "churn_risk" : "active");
        return segments;
    }

    private double round(double value) {
        return Math.round(value * 10_000.0) / 10_000.0;
    }

    public record Input(String userId, RecommendationContext context) {
    }
}
