package com.taskboard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * TaskBoard API — Entry Point
 * 
 * @SpringBootApplication combines:
 *   @Configuration — this is a config class
 *   @EnableAutoConfiguration — auto-configure based on dependencies
 *   @ComponentScan — scan this package for @Component, @Service, @Controller, etc.
 *
 * @EnableAsync — enables @Async method support for background notifications
 *
 * Redis auto-config is excluded because we use @Async instead of BullMQ queues.
 */
@SpringBootApplication(exclude = {RedisAutoConfiguration.class, RedisRepositoriesAutoConfiguration.class})
@EnableAsync
public class TaskboardApplication {
    public static void main(String[] args) {
        SpringApplication.run(TaskboardApplication.class, args);
    }
}
