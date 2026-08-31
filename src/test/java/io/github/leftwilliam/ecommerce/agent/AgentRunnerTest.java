package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.config.AgentProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentRunnerTest {

    private final ExecutorService workers = Executors.newFixedThreadPool(2);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

    @AfterEach
    void tearDown() {
        workers.shutdownNow();
        scheduler.shutdownNow();
        meterRegistry.close();
    }

    @Test
    void retriesThenReturnsFallback() {
        AgentRunner runner = runner(Duration.ofSeconds(1), 2);
        Agent<String, String> failingAgent = new Agent<>() {
            @Override
            public String name() {
                return "failing-agent";
            }

            @Override
            public String execute(String input) {
                throw new IllegalStateException("upstream unavailable");
            }

            @Override
            public String fallback(String input, Throwable cause) {
                return "fallback";
            }
        };

        AgentExecution<String> execution = runner.submit(failingAgent, "request").join();

        assertThat(execution.output()).isEqualTo("fallback");
        assertThat(execution.fallbackUsed()).isTrue();
        assertThat(execution.attempts()).isEqualTo(2);
        assertThat(execution.error()).isEqualTo("IllegalStateException");
    }

    @Test
    void cancelsSlowAgentAtDeadline() {
        AgentRunner runner = runner(Duration.ofMillis(30), 1);
        Agent<String, String> slowAgent = new Agent<>() {
            @Override
            public String name() {
                return "slow-agent";
            }

            @Override
            public String execute(String input) throws InterruptedException {
                Thread.sleep(500);
                return "late";
            }

            @Override
            public String fallback(String input, Throwable cause) {
                return "on-time";
            }
        };

        AgentExecution<String> execution = runner.submit(slowAgent, "request").join();

        assertThat(execution.output()).isEqualTo("on-time");
        assertThat(execution.error()).isEqualTo("timeout");
        assertThat(execution.latencyMs()).isLessThan(300);
    }

    @Test
    void completesExceptionallyWhenFallbackAlsoFails() {
        AgentRunner runner = runner(Duration.ofSeconds(1), 1);
        Agent<String, String> brokenAgent = new Agent<>() {
            @Override
            public String name() {
                return "broken-agent";
            }

            @Override
            public String execute(String input) {
                throw new IllegalStateException("primary failed");
            }

            @Override
            public String fallback(String input, Throwable cause) {
                throw new IllegalArgumentException("fallback failed");
            }
        };

        assertThatThrownBy(() -> runner.submit(brokenAgent, "request").join())
                .hasCauseInstanceOf(IllegalArgumentException.class);
    }

    private AgentRunner runner(Duration timeout, int attempts) {
        AgentProperties properties = new AgentProperties(timeout, attempts, Duration.ofMillis(1), 2);
        return new AgentRunner(properties, workers, scheduler, meterRegistry);
    }
}
