package io.github.leftwilliam.ecommerce.copy;

import io.github.leftwilliam.ecommerce.domain.MarketingCopy;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "none", matchIfMissing = true)
public class TemplateMarketingCopyGenerator implements MarketingCopyGenerator {

    @Override
    public List<MarketingCopy> generate(UserProfile profile, List<Product> products) {
        String tone = resolveTone(profile);
        return products.stream()
                .map(product -> new MarketingCopy(
                        product.productId(),
                        "%s：%s，售价 ¥%s，适合关注%s的用户。".formatted(
                                tone, product.name(), product.price().stripTrailingZeros().toPlainString(),
                                String.join("、", product.tags()))))
                .toList();
    }

    private String resolveTone(UserProfile profile) {
        if (profile.segments().contains("new_user")) {
            return "入门精选";
        }
        if (profile.segments().contains("high_value")) {
            return "品质推荐";
        }
        if (profile.segments().contains("price_sensitive")) {
            return "理性之选";
        }
        return "为你推荐";
    }
}
