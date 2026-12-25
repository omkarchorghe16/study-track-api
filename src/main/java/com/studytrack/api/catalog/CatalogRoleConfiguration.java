package com.studytrack.api.catalog;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Up to three writing jobs run at once, to stay near the free AI providers' rate limits; the rest wait in turn. */
@Configuration
public class CatalogRoleConfiguration {
    public static final String WRITING_EXECUTOR = "catalogWritingExecutor";
    private static final int THREADS = 3;
    private static final int QUEUE_CAPACITY = 1000;

    @Bean(name = WRITING_EXECUTOR)
    public ThreadPoolTaskExecutor catalogWritingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(THREADS);
        executor.setMaxPoolSize(THREADS);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setThreadNamePrefix("writing-");
        executor.initialize();
        return executor;
    }
}
