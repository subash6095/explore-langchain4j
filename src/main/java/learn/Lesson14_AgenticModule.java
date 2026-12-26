package learn;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import learn.shared.Bookstore;
import learn.shared.BookstoreTools;
import learn.shared.Models;

import java.util.Map;

/**
 * LESSON 14 — The langchain4j-agentic module: Lesson 7's patterns as ready-made building blocks.
 *
 * Agents share an AgenticScope (a map of variables). Each agent reads its inputs from the map by parameter
 * name and writes its answer under its outputKey. The workflows:
 *   A. SEQUENCE + LOOP : write, then (score -> improve) until good enough. Control flow is in Java.
 *   B. SUPERVISOR      : an LLM decides which agent to call.
 * Also available: parallelBuilder() and conditionalBuilder().
 */
public class Lesson14_AgenticModule {

    public interface Writer {
        @UserMessage("Write a one-sentence sales pitch for the book '{{book}}'.")
        @Agent("Writes a book pitch")
        String write(@V("book") String book);
    }

    public interface Critic {
        @UserMessage("Score this pitch from 0.0 to 1.0 for being vivid and under 25 words. Reply with the number only.\n{{pitch}}")
        @Agent("Scores a pitch")
        double score(@V("pitch") String pitch);
    }

    public interface Editor {
        @UserMessage("Make this pitch more vivid and under 25 words. Reply with the pitch only.\n{{pitch}}")
        @Agent("Improves a pitch")
        String improve(@V("pitch") String pitch);
    }

    public interface OrderExpert {
        @UserMessage("Answer using your tools: {{request}}")
        @Agent("Looks up order status and refunds")
        String orders(@V("request") String request);
    }

    public interface CatalogExpert {
        @UserMessage("Answer using your tools: {{request}}")
        @Agent("Looks up books, prices and stock")
        String catalog(@V("request") String request);
    }

    public static void run() {
        ChatModel model = Models.chat();

        System.out.println("--- A. sequence with a loop inside");
        var writer = AgenticServices.agentBuilder(Writer.class).chatModel(model).outputKey("pitch").build();
        var critic = AgenticServices.agentBuilder(Critic.class).chatModel(model).outputKey("score").build();
        var editor = AgenticServices.agentBuilder(Editor.class).chatModel(model).outputKey("pitch").build();

        var reviewLoop = AgenticServices.loopBuilder()
                .subAgents(critic, editor)
                .maxIterations(3)                                   // always cap a loop
                .exitCondition(scope -> scope.readState("score", 0.0) >= 0.8)
                .build();

        UntypedAgent pipeline = AgenticServices.sequenceBuilder()
                .subAgents(writer, reviewLoop)
                .outputKey("pitch")
                .build();

        System.out.println(pipeline.invoke(Map.of("book", "Effective Java")));

        System.out.println("\n--- B. supervisor");
        var tools = new BookstoreTools(new Bookstore());
        var orders = AgenticServices.agentBuilder(OrderExpert.class).chatModel(model).tools(tools).outputKey("orderInfo").build();
        var catalog = AgenticServices.agentBuilder(CatalogExpert.class).chatModel(model).tools(tools).outputKey("bookInfo").build();

        SupervisorAgent supervisor = AgenticServices.supervisorBuilder()
                .chatModel(model)
                .subAgents(orders, catalog)
                .responseStrategy(SupervisorResponseStrategy.SUMMARY)   // combine, not just the last answer
                .maxAgentsInvocations(4)
                .build();

        System.out.println(supervisor.invoke("Where is order A-1001, and is Effective Java in stock?"));
    }

    public static void main(String[] args) { run(); }
}
