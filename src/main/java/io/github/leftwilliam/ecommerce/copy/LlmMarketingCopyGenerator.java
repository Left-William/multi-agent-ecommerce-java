package io.github.leftwilliam.ecommerce.copy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.leftwilliam.ecommerce.domain.MarketingCopy;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai")
public class LlmMarketingCopyGenerator implements MarketingCopyGenerator {

    private static final String SYSTEM_PROMPT = """
            你是电商营销文案助手。文案必须客观、克制，不得编造折扣、销量或用户评价。
            为每个商品生成一条 30 至 50 字的中文文案。
            仅返回 JSON 数组，字段为 product_id 和 copy。
            """;

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public LlmMarketingCopyGenerator(ChatClient.Builder builder, ObjectMapper objectMapper) {
        this.chatClient = builder.build();
        this.objectMapper = objectMapper;
    }

    @Override
    public List<MarketingCopy> generate(UserProfile profile, List<Product> products) {
        String response = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(userPrompt(profile, products))
                .call()
                .content();
        return parse(response);
    }

    private String userPrompt(UserProfile profile, List<Product> products) {
        try {
            return "用户分群：%s%n商品：%s".formatted(
                    profile.segments(), objectMapper.writeValueAsString(products));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Unable to serialize products", exception);
        }
    }

    private List<MarketingCopy> parse(String response) {
        if (response == null || response.isBlank()) {
            throw new IllegalArgumentException("LLM returned an empty response");
        }
        String json = extractJsonArray(response);
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("LLM response is not valid JSON", exception);
        }
    }

    private String extractJsonArray(String response) {
        int start = response.indexOf('[');
        int end = response.lastIndexOf(']');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("LLM response does not contain a JSON array");
        }
        return response.substring(start, end + 1);
    }
}
