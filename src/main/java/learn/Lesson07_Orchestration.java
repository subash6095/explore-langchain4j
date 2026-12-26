package learn;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import learn.shared.Bookstore;
import learn.shared.BookstoreTools;
import learn.shared.Models;

import java.util.concurrent.CompletableFuture;

/**
 * LESSON 7 — Agent orchestration: several small specialists instead of one
 * giant prompt.
 *
 * Why: a focused agent has a short prompt, few tools (so fewer wrong tool
 * choices), and is easy to evaluate.
 * Three classic patterns, all built from the same AiServices you already know:
 *
 * A. ROUTER (workflow) : cheap classifier picks ONE specialist. Deterministic
 * control flow in Java.
 * B. SUPERVISOR (agentic) : an LLM "manager" sees specialists AS TOOLS and
 * decides who to call, in what order,
 * how many times. Flexible, but less predictable — keep
 * maxSequentialToolsInvocations low.
 * C. PARALLEL fan-out : independent sub-tasks run concurrently, then a
 * synthesiser merges them.
 *
 * (LangChain4j also ships an optional langchain4j-agentic module with
 * ready-made sequential/parallel/loop/
 * supervisor agents. We hand-roll the patterns here so you can see exactly what
 * they are made of.)
 */
public class Lesson07_Orchestration {

    // ===== specialists =====
    public interface OrderAgent {
        @SystemMessage("You handle order questions only. Use tools. Reply in at most 2 sentences.")
        String handle(String request);
    }

    public interface CatalogAgent {
        @SystemMessage("You handle book catalogue questions only (price, stock, authors). Use tools. Max 2 sentences.")
        String handle(String request);
    }

    public interface PolicyAgent { // reuse the RAG agent's retriever from Lesson 5
        @SystemMessage("Answer PageTurner policy questions using only the provided context. Max 2 sentences.")
        String handle(String request);
    }

    // ===== A. router =====
    public enum Route {
        ORDERS, CATALOG, POLICY
    }

    public interface Router {
        @UserMessage("""
                Which department should handle this customer message?
                ORDERS: status of a specific order, refunds
                CATALOG: book price, stock, authors
                POLICY: general rules on returns, shipping, loyalty points, gift cards
                Message: {{msg}}""")
        Route route(@V("msg") String msg);
    }

    // ===== B. supervisor: specialists exposed as tools =====
    public static class SpecialistTools {
        private final OrderAgent orders;
        private final CatalogAgent catalog;
        private final PolicyAgent policy;

        SpecialistTools(OrderAgent o, CatalogAgent c, PolicyAgent p) {
            orders = o;
            catalog = c;
            policy = p;
        }

        @Tool("Ask the orders specialist about an order's status or refunds.")
        public String askOrders(@P("self-contained question") String q) {
            return orders.handle(q);
        }

        @Tool("Ask the catalogue specialist about books: price, stock, authors.")
        public String askCatalog(@P("self-contained question") String q) {
            return catalog.handle(q);
        }

        @Tool("Ask the policy specialist about returns, shipping, loyalty points or gift cards.")
        public String askPolicy(@P("self-contained question") String q) {
            return policy.handle(q);
        }
    }

    public interface Supervisor {
        @SystemMessage("""
                You coordinate specialist agents to fully answer the customer's message. Break it into
                self-contained questions, call the right specialists, then write ONE friendly final answer.""")
        String handle(String message);
    }

    // ===== C. synthesiser for parallel fan-out =====
    public interface Synthesizer {
        @UserMessage("Combine these two partial answers into one short reply.\nBooks: {{books}}\nPolicy: {{policy}}")
        String merge(@V("books") String books, @V("policy") String policy);
    }

    public static void run() {
        ChatModel model = Models.chat();
        Bookstore store = new Bookstore();

        OrderAgent orders = AiServices.builder(OrderAgent.class).chatModel(model).tools(new BookstoreTools(store))
                .build();
        CatalogAgent catalog = AiServices.builder(CatalogAgent.class).chatModel(model).tools(new BookstoreTools(store))
                .build();
        PolicyAgent policy = AiServices.builder(PolicyAgent.class).chatModel(model)
                .contentRetriever(Lesson05_Rag.buildRetriever()).build();
        Router router = AiServices.create(Router.class, model);

        System.out.println("=== A. ROUTER");
        for (String msg : new String[] { "Where is order A-1001?", "Is Effective Java in stock?",
                "Can I return a book after 3 weeks?" }) {
            Route r = router.route(msg);
            String answer = switch (r) {
                case ORDERS -> orders.handle(msg);
                case CATALOG -> catalog.handle(msg);
                case POLICY -> policy.handle(msg);
            };
            System.out.println("\nuser> " + msg + "\n   routed to " + r + "\nagent> " + answer);
        }

        System.out.println("\n=== B. SUPERVISOR (multi-department question)");
        Supervisor supervisor = AiServices.builder(Supervisor.class)
                .chatModel(model)
                .tools(new SpecialistTools(orders, catalog, policy))
                .maxSequentialToolsInvocations(6)
                .build();
        System.out.println(supervisor.handle(
                "Is Designing Data-Intensive Applications in stock, and how long does shipping take? Also, where's order A-1001?"));

        System.out.println("\n=== C. PARALLEL fan-out + synthesis");
        Synthesizer synth = AiServices.create(Synthesizer.class, model);
        CompletableFuture<String> books = CompletableFuture
                .supplyAsync(() -> catalog.handle("Is Clean Code in stock?"));
        CompletableFuture<String> pol = CompletableFuture
                .supplyAsync(() -> policy.handle("Is shipping free over 40 dollars?"));
        System.out.println(synth.merge(books.join(), pol.join()));
    }

    public static void main(String[] args) {
        run();
    }
}
