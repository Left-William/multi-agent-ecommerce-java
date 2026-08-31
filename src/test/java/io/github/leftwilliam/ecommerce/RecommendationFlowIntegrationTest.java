package io.github.leftwilliam.ecommerce;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecommendationFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void runsTheCompleteAgentPipelineWithoutExternalLlm() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "user_id": "interview-demo",
                                  "scene": "homepage",
                                  "num_items": 3,
                                  "context": {
                                    "recent_views": ["手机", "耳机"],
                                    "average_order_amount": 1200,
                                    "purchase_count_last30_days": 4,
                                    "last_purchase_days": 7
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETE"))
                .andExpect(jsonPath("$.products.length()").value(3))
                .andExpect(jsonPath("$.marketing_copies.length()").value(3))
                .andExpect(jsonPath("$.agent_diagnostics.user-profile.successful").value(true))
                .andExpect(jsonPath("$.agent_diagnostics.product-recommendation.successful").value(true));
    }
}
