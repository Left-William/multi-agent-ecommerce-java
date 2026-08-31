package io.github.leftwilliam.ecommerce.experiment;

import io.github.leftwilliam.ecommerce.domain.ExperimentAssignment;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExperimentServiceTest {

    private final ExperimentService service = new ExperimentService();

    @Test
    void assignmentIsStableForTheSameUser() {
        ExperimentAssignment first = service.assign("user-42");
        ExperimentAssignment second = service.assign("user-42");

        assertThat(second).isEqualTo(first);
        assertThat(first.bucket()).isBetween(0, 99);
    }
}
