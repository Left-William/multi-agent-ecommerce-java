package io.github.leftwilliam.ecommerce.api;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        int status,
        String code,
        String message,
        String path,
        Map<String, String> fieldErrors,
        Instant timestamp
) {
}
