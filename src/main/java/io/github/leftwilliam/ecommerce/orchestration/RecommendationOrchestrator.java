package io.github.leftwilliam.ecommerce.orchestration;

import io.github.leftwilliam.ecommerce.agent.AgentExecution;
import io.github.leftwilliam.ecommerce.agent.AgentRunner;
import io.github.leftwilliam.ecommerce.agent.InventoryAgent;
import io.github.leftwilliam.ecommerce.agent.MarketingCopyAgent;
import io.github.leftwilliam.ecommerce.agent.ProductRecommendationAgent;
import io.github.leftwilliam.ecommerce.agent.UserProfileAgent;
import io.github.leftwilliam.ecommerce.domain.AgentDiagnostic;
import io.github.leftwilliam.ecommerce.domain.ExperimentAssignment;
import io.github.leftwilliam.ecommerce.domain.InventoryAssessment;
import io.github.leftwilliam.ecommerce.domain.MarketingCopy;
import io.github.leftwilliam.ecommerce.domain.PipelineStatus;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.RecommendationRequest;
import io.github.leftwilliam.ecommerce.domain.RecommendationResponse;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import io.github.leftwilliam.ecommerce.experiment.ExperimentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Coordinates the agent DAG and owns cross-agent consistency rules. */
@Service
public class RecommendationOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(RecommendationOrchestrator.class);

    private final AgentRunner agentRunner;
    private final UserProfileAgent userProfileAgent;
    private final ProductRecommendationAgent productRecommendationAgent;
    private final InventoryAgent inventoryAgent;
    private final MarketingCopyAgent marketingCopyAgent;
    private final ExperimentService experimentService;

    public RecommendationOrchestrator(
            AgentRunner agentRunner,
            UserProfileAgent userProfileAgent,
            ProductRecommendationAgent productRecommendationAgent,
            InventoryAgent inventoryAgent,
            MarketingCopyAgent marketingCopyAgent,
            ExperimentService experimentService) {
        this.agentRunner = agentRunner;
        this.userProfileAgent = userProfileAgent;
        this.productRecommendationAgent = productRecommendationAgent;
        this.inventoryAgent = inventoryAgent;
        this.marketingCopyAgent = marketingCopyAgent;
        this.experimentService = experimentService;
    }

    public RecommendationResponse recommend(RecommendationRequest request) {
        String requestId = UUID.randomUUID().toString();
        long startedAt = System.nanoTime();
        ExperimentAssignment experiment = experimentService.assign(request.userId());

        AgentExecution<UserProfile> profileExecution = agentRunner.submit(
                userProfileAgent,
                new UserProfileAgent.Input(request.userId(), request.resolvedContext()))
                .join();

        int candidateLimit = Math.min(request.resolvedNumItems() * 2, 20);
        AgentExecution<List<Product>> recommendationExecution = agentRunner.submit(
                productRecommendationAgent,
                new ProductRecommendationAgent.Input(
                        profileExecution.output(), candidateLimit, experiment.strategy()))
                .join();

        List<Product> candidates = recommendationExecution.output();
        CompletableFuture<AgentExecution<InventoryAssessment>> inventoryFuture = agentRunner.submit(
                inventoryAgent, new InventoryAgent.Input(candidates));
        CompletableFuture<AgentExecution<List<MarketingCopy>>> copyFuture = agentRunner.submit(
                marketingCopyAgent, new MarketingCopyAgent.Input(profileExecution.output(), candidates));
        CompletableFuture.allOf(inventoryFuture, copyFuture).join();

        AgentExecution<InventoryAssessment> inventoryExecution = inventoryFuture.join();
        AgentExecution<List<MarketingCopy>> copyExecution = copyFuture.join();
        Set<String> availableIds = inventoryExecution.output().availableProductIds();
        List<Product> products = candidates.stream()
                .filter(product -> availableIds.contains(product.productId()))
                .limit(request.resolvedNumItems())
                .toList();
        Set<String> selectedIds = products.stream().map(Product::productId).collect(java.util.stream.Collectors.toSet());
        List<MarketingCopy> copies = copyExecution.output().stream()
                .filter(copy -> selectedIds.contains(copy.productId()))
                .toList();

        Map<String, AgentDiagnostic> diagnostics = diagnostics(
                profileExecution, recommendationExecution, inventoryExecution, copyExecution);
        PipelineStatus status = diagnostics.values().stream().anyMatch(AgentDiagnostic::fallbackUsed)
                ? PipelineStatus.DEGRADED
                : PipelineStatus.COMPLETE;
        long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);

        log.info("Recommendation completed requestId={} userId={} status={} products={} latencyMs={}",
                requestId, request.userId(), status, products.size(), latencyMs);
        return new RecommendationResponse(
                requestId,
                request.userId(),
                request.resolvedScene(),
                status,
                products,
                copies,
                experiment,
                diagnostics,
                latencyMs,
                Instant.now());
    }

    @SafeVarargs
    private Map<String, AgentDiagnostic> diagnostics(AgentExecution<?>... executions) {
        Map<String, AgentDiagnostic> diagnostics = new LinkedHashMap<>();
        for (AgentExecution<?> execution : executions) {
            diagnostics.put(execution.agentName(), execution.diagnostic());
        }
        return Map.copyOf(diagnostics);
    }
}
