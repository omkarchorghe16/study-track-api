package com.studytrack.api.catalog;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** One thread writes the topics of new roles, one role at a time, to respect the AI provider's rate limit. */
@Configuration
public class CatalogRoleConfiguration {
    public static final String ROLE_EXECUTOR = "roleTaskExecutor";
    private static final int QUEUE_CAPACITY = 1000;

    @Bean(name = ROLE_EXECUTOR)
    public ThreadPoolTaskExecutor roleTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setThreadNamePrefix("role-");
        executor.initialize();
        return executor;
    }
}
