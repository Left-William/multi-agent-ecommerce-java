package io.github.leftwilliam.ecommerce.copy;

import io.github.leftwilliam.ecommerce.domain.MarketingCopy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarketingCompliancePolicyTest {

    private final MarketingCompliancePolicy policy = new MarketingCompliancePolicy();

    @Test
    void masksProhibitedClaims() {
        MarketingCopy sanitized = policy.sanitize(
                new MarketingCopy("P001", "全球首款万能配件，100%适合所有人"));

        assertThat(sanitized.copy()).doesNotContain("全球首", "万能", "100%");
        assertThat(sanitized.copy()).contains("***");
    }
}
