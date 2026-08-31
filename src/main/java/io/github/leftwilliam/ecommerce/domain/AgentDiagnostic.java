package io.github.leftwilliam.ecommerce.domain;

public record AgentDiagnostic(
        boolean successful,
        boolean fallbackUsed,
        int attempts,
        long latencyMs,
        double confidence,
        String error
) {
}
