package io.github.leftwilliam.ecommerce.agent;

public interface Agent<I, O> {

    String name();

    O execute(I input) throws Exception;

    O fallback(I input, Throwable cause);

    default double confidence() {
        return 1.0;
    }

    default double fallbackConfidence() {
        return 0.25;
    }
}
