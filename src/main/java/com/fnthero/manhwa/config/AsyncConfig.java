package com.fnthero.manhwa.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {
    @Bean(name = "fileProcessingExecutor")
    public TaskExecutor imageProcessingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2); // 병렬로 실행될 스레드 수 설정
        executor.setMaxPoolSize(2); // 최대 스레드 수 설정
        executor.setQueueCapacity(10000); // 대기열 크기 설정
        executor.setThreadNamePrefix("FileProcessing-"); // 스레드 이름 접두사 설정
        executor.initialize();
        return executor;
    }
}
