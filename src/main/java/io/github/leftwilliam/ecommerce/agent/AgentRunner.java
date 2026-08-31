package io.github.leftwilliam.ecommerce.agent;

import io.github.leftwilliam.ecommerce.config.AgentProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

/** Applies retry, timeout, fallback, and metrics consistently to every agent. */
@Component
public class AgentRunner {

    private static final Logger log = LoggerFactory.getLogger(AgentRunner.class);

    private final AgentProperties properties;
    private final ExecutorService workerPool;
    private final ScheduledExecutorService timeoutScheduler;
    private final MeterRegistry meterRegistry;

    public AgentRunner(
            AgentProperties properties,
            @Qualifier("agentWorkerExecutor") ExecutorService workerPool,
            @Qualifier("agentTimeoutScheduler") ScheduledExecutorService timeoutScheduler,
            MeterRegistry meterRegistry) {
        this.properties = properties;
        this.workerPool = workerPool;
        this.timeoutScheduler = timeoutScheduler;
        this.meterRegistry = meterRegistry;
    }

    public <I, O> CompletableFuture<AgentExecution<O>> submit(Agent<I, O> agent, I input) {
        Objects.requireNonNull(agent, "agent must not be null");
        long startedAt = System.nanoTime();
        AtomicInteger attempts = new AtomicInteger();
        CompletableFuture<AgentExecution<O>> result = new CompletableFuture<>();

        Future<?> workerTask = workerPool.submit(() -> {
            try {
                O output = executeWithRetry(agent, input, attempts);
                result.complete(success(agent, output, attempts.get(), startedAt));
            } catch (Exception failure) {
                completeWithFallback(result, agent, input, failure, attempts.get(), startedAt);
            }
        });

        ScheduledFuture<?> timeoutTask = timeoutScheduler.schedule(() -> {
            TimeoutException timeout = new TimeoutException(
                    "Agent '%s' exceeded %s".formatted(agent.name(), properties.timeout()));
            if (completeWithFallback(result, agent, input, timeout, attempts.get(), startedAt)) {
                workerTask.cancel(true);
            }
        }, properties.timeout().toMillis(), TimeUnit.MILLISECONDS);

        result.whenComplete((execution, failure) -> {
            timeoutTask.cancel(false);
            if (execution != null) {
                if (execution.fallbackUsed()) {
                    log.warn("Agent {} switched to fallback after {} attempt(s): {}",
                            execution.agentName(), execution.attempts(), execution.error());
                }
                recordMetrics(execution);
            }
        });
        return result;
    }

    private <I, O> O executeWithRetry(Agent<I, O> agent, I input, AtomicInteger attempts) throws Exception {
        Exception lastFailure = null;
        for (int attempt = 1; attempt <= properties.maxAttempts(); attempt++) {
            attempts.set(attempt);
            try {
                return agent.execute(input);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw interrupted;
            } catch (Exception failure) {
                lastFailure = failure;
                log.warn("Agent {} attempt {}/{} failed: {}",
                        agent.name(), attempt, properties.maxAttempts(), failure.getMessage());
                if (attempt < properties.maxAttempts()) {
                    sleepBeforeRetry(attempt);
                }
            }
        }
        throw Objects.requireNonNull(lastFailure);
    }

    private void sleepBeforeRetry(int attempt) throws InterruptedException {
        long multiplier = 1L << Math.min(attempt - 1, 10);
        Thread.sleep(properties.retryBackoff().multipliedBy(multiplier).toMillis());
    }

    private <O> AgentExecution<O> success(Agent<?, O> agent, O output, int attempts, long startedAt) {
        return new AgentExecution<>(
                agent.name(), output, true, false, attempts, elapsedMillis(startedAt), agent.confidence(), null);
    }

    private <I, O> AgentExecution<O> fallback(
            Agent<I, O> agent, I input, Throwable failure, int attempts, long startedAt) {
        O output = Objects.requireNonNull(agent.fallback(input, failure), "Agent fallback returned null");
        String error = failure instanceof TimeoutException ? "timeout" : failure.getClass().getSimpleName();
        return new AgentExecution<>(
                agent.name(), output, false, true, attempts, elapsedMillis(startedAt),
                agent.fallbackConfidence(), error);
    }

    private <I, O> boolean completeWithFallback(
            CompletableFuture<AgentExecution<O>> result,
            Agent<I, O> agent,
            I input,
            Throwable failure,
            int attempts,
            long startedAt) {
        try {
            return result.complete(fallback(agent, input, failure, attempts, startedAt));
        } catch (RuntimeException fallbackFailure) {
            log.error("Agent {} fallback failed", agent.name(), fallbackFailure);
            return result.completeExceptionally(fallbackFailure);
        }
    }

    private void recordMetrics(AgentExecution<?> execution) {
        String outcome = execution.fallbackUsed() ? "fallback" : "success";
        Counter.builder("ecommerce.agent.executions")
                .tag("agent", execution.agentName())
                .tag("outcome", outcome)
                .register(meterRegistry)
                .increment();
        Timer.builder("ecommerce.agent.duration")
                .tag("agent", execution.agentName())
                .tag("outcome", outcome)
                .register(meterRegistry)
                .record(Duration.ofMillis(execution.latencyMs()));
    }

    private long elapsedMillis(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }
}
