package learn;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import learn.shared.Bookstore;
import learn.shared.BookstoreTools;
import learn.shared.Models;

/**
 * LESSON 4 — Tool calling (function calling).
 *
 * The loop LangChain4j runs for you:
 *   1. send messages + tool specifications (name, description, JSON schema derived from your @Tool methods)
 *   2. model replies NOT with text but with a ToolExecutionRequest ("call getOrderStatus with orderId=A-1001")
 *   3. LangChain4j invokes your Java method, wraps the return value in a ToolExecutionResultMessage
 *   4. it calls the model again; repeat until the model answers in plain text
 *
 * The model never executes anything — it only *asks*. Your code decides what actually runs.
 * Returning Result<String> instead of String exposes the tool calls that happened (great for tests, see Lesson 8).
 */
public class Lesson04_Tools {

    public interface SupportAgent {
        @SystemMessage("""
                You are PageTurner's support agent. Use the tools to look up real data; never guess prices,
                stock or order status. Be concise.""")
        Result<String> chat(String message);
    }

    public static SupportAgent buildAgent(Bookstore store) {
        return AiServices.builder(SupportAgent.class)
                .chatModel(Models.chat())
                .tools(new BookstoreTools(store))
                .chatMemory(MessageWindowChatMemory.withMaxMessages(20))
                .maxSequentialToolsInvocations(5)   // safety valve against infinite tool loops
                .build();
    }

    public static void run() {
        SupportAgent agent = buildAgent(new Bookstore());

        ask(agent, "Where is order A-1001?");                              // one tool call
        ask(agent, "Do you have anything by Martin?");                     // search tool
        ask(agent, "Is Clean Code in stock, and what's the status of order A-1002?");  // several calls, maybe parallel
        ask(agent, "What's the capital of France?");                       // NO tool needed — model decides
    }

    static void ask(SupportAgent agent, String q) {
        System.out.println("\nuser> " + q);
        Result<String> r = agent.chat(q);
        r.toolExecutions().forEach(t ->
                System.out.println("   [tool] " + t.request().name() + "(" + t.request().arguments() + ") -> " + t.result()));
        System.out.println("agent> " + r.content());
    }

    public static void main(String[] args) { run(); }
}
