package com.allinedu.drafting.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Executor "telarExecutor": 1 a 2 hilos y cola chica. waitForTasksToCompleteOnShutdown
 * hace que al apagar el servidor termine la sesión que está generando.
 */
@Configuration
class TelarAsyncConfig {

    @Bean(name = "telarExecutor")
    ThreadPoolTaskExecutor telarExecutor(TelarExecutorProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.coreSize());
        executor.setMaxPoolSize(properties.maxSize());
        executor.setQueueCapacity(properties.queueCapacity());
        executor.setThreadNamePrefix("telar-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(properties.awaitTerminationSeconds());
        executor.initialize();
        return executor;
    }
}
