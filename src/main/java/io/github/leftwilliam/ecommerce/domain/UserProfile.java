package io.github.leftwilliam.ecommerce.domain;

import java.math.BigDecimal;
import java.util.Set;

public record UserProfile(
        String userId,
        Set<String> segments,
        Set<String> preferredCategories,
        BigDecimal minimumPrice,
        BigDecimal maximumPrice,
        double rfmScore
) {
}
