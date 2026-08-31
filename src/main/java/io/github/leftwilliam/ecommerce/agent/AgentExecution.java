package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.domain.AgentDiagnostic;

public record AgentExecution<T>(
        String agentName,
        T output,
        boolean successful,
        boolean fallbackUsed,
        int attempts,
        long latencyMs,
        double confidence,
        String error
) {

    public AgentDiagnostic diagnostic() {
        return new AgentDiagnostic(successful, fallbackUsed, attempts, latencyMs, confidence, error);
    }
}
