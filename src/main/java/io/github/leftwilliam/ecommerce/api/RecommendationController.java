package io.github.leftwilliam.ecommerce.api;

import io.github.leftwilliam.ecommerce.domain.ExperimentAssignment;
import io.github.leftwilliam.ecommerce.domain.RecommendationRequest;
import io.github.leftwilliam.ecommerce.domain.RecommendationResponse;
import io.github.leftwilliam.ecommerce.experiment.ExperimentService;
import io.github.leftwilliam.ecommerce.orchestration.RecommendationOrchestrator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1")
public class RecommendationController {

    private final RecommendationOrchestrator orchestrator;
    private final ExperimentService experimentService;

    public RecommendationController(
            RecommendationOrchestrator orchestrator,
            ExperimentService experimentService) {
        this.orchestrator = orchestrator;
        this.experimentService = experimentService;
    }

    @PostMapping("/recommendations")
    public RecommendationResponse recommend(@Valid @RequestBody RecommendationRequest request) {
        return orchestrator.recommend(request);
    }

    @GetMapping("/experiments/recommendation-ranking/{userId}")
    public ExperimentAssignment assignment(
            @PathVariable @NotBlank @Size(max = 64) String userId) {
        return experimentService.assign(userId);
    }
}
