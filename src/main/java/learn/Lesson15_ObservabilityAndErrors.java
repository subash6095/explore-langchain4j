package learn;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.exception.LangChain4jException;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolErrorHandlerResult;
import learn.shared.Models;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * LESSON 15 — Observability and error handling.
 *
 * Observe: a ChatModelListener sees every model call. Count tokens (= cost) and time (= user experience).
 *          One user question can be several calls, so measure here, not around the agent method.
 * Errors:  A. the model call fails   -> LangChain4j throws a LangChain4jException subtype. Catch it.
 *                                       (maxRetries already retries temporary failures.)
 *          B. your tool throws       -> decide what the MODEL is told; never leak internal details.
 */
public class Lesson15_ObservabilityAndErrors {

    public static class Metrics implements ChatModelListener {
        public final AtomicInteger calls = new AtomicInteger();
        public final AtomicInteger tokens = new AtomicInteger();

        @Override
        public void onRequest(ChatModelRequestContext ctx) {
            ctx.attributes().put("start", System.nanoTime());    // attributes travel to onResponse
        }

        @Override
        public void onResponse(ChatModelResponseContext ctx) {
            long ms = (System.nanoTime() - (long) ctx.attributes().get("start")) / 1_000_000;
            var usage = ctx.chatResponse().tokenUsage();
            calls.incrementAndGet();
            tokens.addAndGet(usage.totalTokenCount());
            System.out.println("   [metric] " + ms + " ms, in=" + usage.inputTokenCount() + " out=" + usage.outputTokenCount());
        }
    }

    public static class FlakyTools {
        @Tool("Get the delivery date of an order")
        public String deliveryDate(String orderId) {
            throw new IllegalStateException("jdbc:postgresql://internal-db refused the connection");
        }
    }

    interface Agent {
        String chat(String message);
    }

    public static void run() {
        var metrics = new Metrics();
        ChatModel model = Models.chatBuilder().listeners(List.of(metrics)).build();

        System.out.println("--- 1. metrics and a failing tool");
        Agent agent = AiServices.builder(Agent.class)
                .chatModel(model)
                .tools(new FlakyTools())
                .toolExecutionErrorHandler((error, context) -> {
                    System.out.println("   [log] tool failed: " + error.getMessage());          // full detail: log only
                    return ToolErrorHandlerResult.text("The order system is unavailable. Apologise briefly.");
                })
                .build();
        System.out.println(agent.chat("When will order A-1001 be delivered?"));
        System.out.println("total: " + metrics.calls + " model calls, " + metrics.tokens + " tokens");

        System.out.println("\n--- 2. wrong model name");
        attempt(Models.chatBuilder().modelName("no-such-model").maxRetries(0).listeners(List.of()).build());

        System.out.println("\n--- 3. timeout");
        attempt(Models.chatBuilder().timeout(Duration.ofMillis(5)).maxRetries(0).listeners(List.of()).build());
    }

    private static void attempt(ChatModel model) {
        try {
            System.out.println(model.chat("Hello"));
        } catch (LangChain4jException e) {
            System.out.println("caught " + e.getClass().getSimpleName() + " - show the user a friendly message");
        }
    }

    public static void main(String[] args) { run(); }
}
