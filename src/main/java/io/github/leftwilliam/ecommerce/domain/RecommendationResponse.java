package io.github.leftwilliam.ecommerce.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RecommendationResponse(
        String requestId,
        String userId,
        String scene,
        PipelineStatus status,
        List<Product> products,
        List<MarketingCopy> marketingCopies,
        ExperimentAssignment experiment,
        Map<String, AgentDiagnostic> agentDiagnostics,
        long totalLatencyMs,
        Instant timestamp
) {
}
