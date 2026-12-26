package learn.spring;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;

/** Spring builds the implementation and picks up the ChatModel, tools and memory provider beans. */
@AiService
public interface SupportAgent {

    @SystemMessage("You are PageTurner's support agent. Use tools for real data. Be concise.")
    String chat(@MemoryId String sessionId, @UserMessage String message);
}
