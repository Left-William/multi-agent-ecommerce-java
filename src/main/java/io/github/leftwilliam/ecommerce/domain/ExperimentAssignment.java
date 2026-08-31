package io.github.leftwilliam.ecommerce.domain;

public record ExperimentAssignment(
        String experimentId,
        String group,
        int bucket,
        RecommendationStrategy strategy
) {
}
