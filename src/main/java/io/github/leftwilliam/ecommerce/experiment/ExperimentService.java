package io.github.leftwilliam.ecommerce.experiment;

import io.github.leftwilliam.ecommerce.domain.ExperimentAssignment;
import io.github.leftwilliam.ecommerce.domain.RecommendationStrategy;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class ExperimentService {

    public static final String RECOMMENDATION_EXPERIMENT = "recommendation-ranking-v1";
    private static final int BUCKET_COUNT = 100;

    public ExperimentAssignment assign(String userId) {
        int bucket = stableBucket(userId, RECOMMENDATION_EXPERIMENT);
        if (bucket < 50) {
            return new ExperimentAssignment(
                    RECOMMENDATION_EXPERIMENT, "control", bucket, RecommendationStrategy.BALANCED);
        }
        return new ExperimentAssignment(
                RECOMMENDATION_EXPERIMENT, "personalized", bucket, RecommendationStrategy.PERSONALIZED);
    }

    int stableBucket(String userId, String experimentId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((experimentId + ':' + userId).getBytes(StandardCharsets.UTF_8));
            return Math.floorMod(ByteBuffer.wrap(hash).getInt(), BUCKET_COUNT);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }
}
