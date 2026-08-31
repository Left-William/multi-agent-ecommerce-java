package io.github.leftwilliam.ecommerce.copy;

import io.github.leftwilliam.ecommerce.domain.MarketingCopy;
import io.github.leftwilliam.ecommerce.domain.Product;
import io.github.leftwilliam.ecommerce.domain.UserProfile;

import java.util.List;

public interface MarketingCopyGenerator {

    List<MarketingCopy> generate(UserProfile profile, List<Product> products);
}
