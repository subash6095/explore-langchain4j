package learn.spring;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** GET /chat?session=alice&message=... A real app would take the session id from the logged-in user. */
@RestController
public class ChatController {

    private final SupportAgent agent;

    public ChatController(SupportAgent agent) { this.agent = agent; }

    @GetMapping("/chat")
    public String chat(@RequestParam String session, @RequestParam String message) {
        return agent.chat(session, message);
    }

    @Configuration
    static class MemoryConfig {
        @Bean
        ChatMemoryProvider chatMemoryProvider() {
            return id -> MessageWindowChatMemory.withMaxMessages(10);
        }
    }
}
