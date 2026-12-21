package demo.order;

import io.github.resilience4j.core.ContextAwareScheduledThreadPoolExecutor;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("resilience")
public class CircuitBreakerTracingConfig {

    @Bean
    Customizer<Resilience4JCircuitBreakerFactory> contextPropagatingCircuitBreakerExecutor() {
        return factory -> {
            ContextAwareScheduledThreadPoolExecutor executor = ContextAwareScheduledThreadPoolExecutor
                    .newScheduledThreadPool()
                    .corePoolSize(8)
                    .build();
            factory.configureExecutorService(executor);
            factory.configureGroupExecutorService(group -> executor);
        };
    }
}
