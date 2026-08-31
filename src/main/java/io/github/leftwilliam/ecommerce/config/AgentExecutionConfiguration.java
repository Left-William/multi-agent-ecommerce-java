package io.github.leftwilliam.ecommerce.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AgentProperties.class)
public class AgentExecutionConfiguration {

    @Bean(destroyMethod = "shutdown")
    ExecutorService agentWorkerExecutor(AgentProperties properties) {
        return Executors.newFixedThreadPool(properties.workerCount(), namedThreads("agent-worker-"));
    }

    @Bean(destroyMethod = "shutdown")
    ScheduledExecutorService agentTimeoutScheduler() {
        return Executors.newSingleThreadScheduledExecutor(namedThreads("agent-timeout-"));
    }

    private ThreadFactory namedThreads(String prefix) {
        AtomicInteger sequence = new AtomicInteger();
        return task -> {
            Thread thread = new Thread(task, prefix + sequence.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
