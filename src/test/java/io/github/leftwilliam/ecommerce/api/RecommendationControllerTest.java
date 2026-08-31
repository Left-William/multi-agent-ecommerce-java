package io.github.leftwilliam.ecommerce.api;

import io.github.leftwilliam.ecommerce.experiment.ExperimentService;
import io.github.leftwilliam.ecommerce.orchestration.RecommendationOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecommendationController.class)
class RecommendationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecommendationOrchestrator orchestrator;

    @MockitoBean
    private ExperimentService experimentService;

    @Test
    void returnsStructuredErrorForInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"user_id":"", "num_items":99}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.field_errors.userId").exists())
                .andExpect(jsonPath("$.field_errors.numItems").exists());
    }
}
