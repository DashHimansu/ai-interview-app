package com.interview;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class InterviewApplication {

    public static void main(String[] args) {
        SpringApplication.run(InterviewApplication.class, args);
    }

    @Bean
    CommandLineRunner printConfig(
            @Value("${spring.ai.openai.base-url:https://api.openai.com}") String baseUrl,
            @Value("${spring.ai.openai.chat.model:NOT_SET}") String model) {
        return args -> {
            System.out.println("\n╔══════════════════════════════════════════════╗");
            System.out.println("║       AI Interview App - Config Check        ║");
            System.out.println("╠══════════════════════════════════════════════╣");
            System.out.println("║  Base URL : " + baseUrl);
            System.out.println("║  Model    : " + model);
            System.out.println("╚══════════════════════════════════════════════╝\n");
        };
    }
}
