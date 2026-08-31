package io.github.leftwilliam.ecommerce.copy;

import io.github.leftwilliam.ecommerce.domain.MarketingCopy;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MarketingCompliancePolicy {

    private static final List<String> PROHIBITED_TERMS = List.of(
            "最好", "第一", "国家级", "全球首", "绝对", "100%", "永久", "万能");

    public MarketingCopy sanitize(MarketingCopy source) {
        String sanitized = source.copy();
        for (String term : PROHIBITED_TERMS) {
            sanitized = sanitized.replace(term, "***");
        }
        return new MarketingCopy(source.productId(), sanitized);
    }
}
