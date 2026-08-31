package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.copy.MarketingCompliancePolicy;
import io.github.leftwilliam.ecommerce.copy.MarketingCopyGenerator;
import io.github.leftwilliam.ecommerce.domain.MarketingCopy;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.UserProfile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MarketingCopyAgent implements Agent<MarketingCopyAgent.Input, List<MarketingCopy>> {

    private final MarketingCopyGenerator generator;
    private final MarketingCompliancePolicy compliancePolicy;

    public MarketingCopyAgent(
            MarketingCopyGenerator generator,
            MarketingCompliancePolicy compliancePolicy) {
        this.generator = generator;
        this.compliancePolicy = compliancePolicy;
    }

    @Override
    public String name() {
        return "marketing-copy";
    }

    @Override
    public List<MarketingCopy> execute(Input input) {
        return generator.generate(input.profile(), input.products()).stream()
                .map(compliancePolicy::sanitize)
                .toList();
    }

    @Override
    public List<MarketingCopy> fallback(Input input, Throwable cause) {
        return input.products().stream()
                .map(product -> new MarketingCopy(
                        product.productId(), "%s，售价 ¥%s。".formatted(
                                product.name(), product.price().stripTrailingZeros().toPlainString())))
                .toList();
    }

    @Override
    public double confidence() {
        return 0.90;
    }

    public record Input(UserProfile profile, List<Product> products) {
    }
}
