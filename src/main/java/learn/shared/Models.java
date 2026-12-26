package learn.shared;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.listener.ChatModelErrorContext;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Properties;

/**
 * One place that builds the ChatModel every lesson uses.
 *
 * Config via environment variables:
 *   OPENAI_API_KEY   required (use any non-empty string, e.g. "ollama", for local servers)
 *   OPENAI_BASE_URL  optional, default https://api.openai.com/v1  (Ollama: http://localhost:11434/v1)
 *   OPENAI_MODEL     optional, default gpt-4o-mini
 */
public final class Models {

    private Models() {}

    /** A ChatModelListener is LangChain4j's observability hook: see every request/response. */
    static final ChatModelListener LOGGER = new ChatModelListener() {
        @Override
        public void onRequest(ChatModelRequestContext ctx) {
            if (Boolean.getBoolean("trace")) {
                System.out.println("    [llm →] " + ctx.chatRequest().messages().size() + " messages, "
                        + ctx.chatRequest().toolSpecifications().size() + " tools offered");
            }
        }

        @Override
        public void onResponse(ChatModelResponseContext ctx) {
            if (Boolean.getBoolean("trace")) {
                var r = ctx.chatResponse();
                System.out.println("    [llm ←] tokens=" + r.tokenUsage() + " finish=" + r.finishReason()
                        + (r.aiMessage().hasToolExecutionRequests()
                        ? " toolCalls=" + r.aiMessage().toolExecutionRequests().stream().map(t -> t.name()).toList()
                        : ""));
            }
        }

        @Override
        public void onError(ChatModelErrorContext ctx) {
            System.out.println("    [llm ✗] " + ctx.error());
        }
    };

    public static ChatModel chat() {
        return chatBuilder().build();
    }

    /** The pre-configured builder, for lessons that need to change a setting (e.g. Lesson 15). */
    public static OpenAiChatModel.OpenAiChatModelBuilder chatBuilder() {
        return OpenAiChatModel.builder()
                .apiKey(apiKey())
                .baseUrl(baseUrl())
                .modelName(modelName())
                .temperature(0.0)               // deterministic-ish: easier to learn from & to evaluate
                .timeout(Duration.ofSeconds(60))
                .maxRetries(2)
                .listeners(List.of(LOGGER));
    }

    /** Same configuration, but the reply arrives token by token (Lesson 9). */
    public static StreamingChatModel streaming() {
        return OpenAiStreamingChatModel.builder()
                .apiKey(apiKey())
                .baseUrl(baseUrl())
                .modelName(modelName())
                .temperature(0.0)
                .timeout(Duration.ofSeconds(60))
                .listeners(List.of(LOGGER))
                .build();
    }

    private static String apiKey() {
        String key = env("OPENAI_API_KEY", "");
        if (key.isBlank()) {
            throw new IllegalStateException(
                    "Set OPENAI_API_KEY first, in .env or the environment (see README).For a free local model use Ollama and set "
                            + "OPENAI_BASE_URL=http://localhost:11434/v1, OPENAI_API_KEY=ollama, OPENAI_MODEL=llama3.1");
        }
        return key;
    }

    private static String baseUrl() { return env("OPENAI_BASE_URL", "https://api.openai.com/v1"); }

    private static String modelName() { return env("OPENAI_MODEL", "gpt-4o-mini"); }

    /** Environment variable first, then the .env file in the working directory, then the fallback. */
    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        if (v == null || v.isBlank()) {
            v = dotEnv().getProperty(name);
        }
        return v == null || v.isBlank() ? fallback : v.trim();
    }

    private static Properties dotEnv() {
        Properties props = new Properties();
        Path file = Path.of(".env");
        if (Files.exists(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                props.load(reader);
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read " + file.toAbsolutePath(), e);
            }
        }
        return props;
    }
}
