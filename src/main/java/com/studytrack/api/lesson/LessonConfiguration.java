package com.studytrack.api.lesson;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Two lessons are written at once, to stay near the free AI providers' rate limits; the rest wait in turn. */
@Configuration
public class LessonConfiguration {
    public static final String LESSON_EXECUTOR = "lessonTaskExecutor";
    private static final int THREADS = 2;
    private static final int QUEUE_CAPACITY = 100;

    @Bean(name = LESSON_EXECUTOR)
    public ThreadPoolTaskExecutor lessonTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(THREADS);
        executor.setMaxPoolSize(THREADS);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setThreadNamePrefix("lesson-");
        executor.initialize();
        return executor;
    }
}
