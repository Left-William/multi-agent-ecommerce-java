package io.github.leftwilliam.ecommerce.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecommendationRequest(
        @NotBlank @Size(max = 64) String userId,
        @Size(max = 32) String scene,
        @Min(1) @Max(20) Integer numItems,
        @Valid RecommendationContext context
) {

    public String resolvedScene() {
        return scene == null || scene.isBlank() ? "homepage" : scene;
    }

    public int resolvedNumItems() {
        return numItems == null ? 5 : numItems;
    }

    public RecommendationContext resolvedContext() {
        return context == null ? RecommendationContext.empty() : context;
    }
}
