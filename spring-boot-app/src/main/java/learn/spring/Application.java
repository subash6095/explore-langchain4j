package learn.spring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * LESSON 18 — LangChain4j in Spring Boot.
 *
 * The same ideas as before, wired by Spring instead of by hand:
 *   application.properties -> ChatModel bean          (was Models.chat())
 *   @AiService interface   -> implemented bean        (was AiServices.builder)
 *   @Component with @Tool  -> tools found on their own (was .tools(...))
 */
@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
