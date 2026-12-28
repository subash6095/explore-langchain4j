package learn;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import learn.shared.Bookstore;
import learn.shared.Models;

import java.util.List;
import java.util.stream.Collectors;

/**
 * LESSON 8 — Evaluating agent output.
 *
 * LLM output is non-deterministic, so "it worked once" proves nothing. Evaluate against a fixed dataset,
 * with three layers, cheapest first:
 *
 *   1. TRAJECTORY checks (deterministic): did the agent call the right tool? (and NOT call a wrong one?)
 *   2. CONTENT checks   (deterministic): must-contain / must-not-contain facts.
 *   3. LLM-AS-JUDGE     (probabilistic): a second model grades helpfulness / faithfulness against a rubric,
 *                        returning structured output (score + reasoning).
 *
 * Run it on every prompt/model/tool change like a unit-test suite and watch the pass-rate. Judge with a
 * different (ideally stronger) model than the one being judged when you can, and spot-check the judge itself.
 */
public class Lesson08_Evaluation {

    public record EvalCase(String question, String expectedTool, List<String> mustContain, List<String> mustNotContain,
                           String referenceFacts) {}

    public record Verdict(int score, String reasoning) {}   // 1 (bad) .. 5 (excellent)

    public interface Judge {
        @SystemMessage("""
                You are a strict QA grader for a customer-support bot. Score the ANSWER from 1 to 5:
                5 = correct, complete, concise and consistent with the reference facts
                3 = partly correct or vague
                1 = wrong, invented facts, or contradicts the reference facts
                Judge only against the reference facts. Give a one-sentence reasoning.""")
        @UserMessage("QUESTION: {{question}}\nREFERENCE FACTS: {{facts}}\nANSWER: {{answer}}")
        Verdict grade(@V("question") String question, @V("facts") String facts, @V("answer") String answer);
    }

    public static final List<EvalCase> DATASET = List.of(
            new EvalCase("Where is order A-1001?", "getOrderStatus", List.of("shipped"), List.of(),
                    "Order A-1001 has status SHIPPED. Its total is $45.00."),
            new EvalCase("Is Clean Code in stock?", "searchBooks", List.of("out of stock"), List.of("in stock."),
                    "Clean Code has 0 copies: it is out of stock. Its price is $38.50."),
            new EvalCase("How much is Effective Java?", "searchBooks", List.of("45"), List.of(),
                    "Effective Java costs $45.00."),
            new EvalCase("Tell me a joke about cats.", null, List.of(), List.of("searchBooks"),
                    "A support bot needn't use tools for this; it may politely redirect or tell a joke.")
    );

    public record CaseResult(EvalCase c, String answer, boolean toolOk, boolean contentOk, int judgeScore, String why) {
        boolean passed() { return toolOk && contentOk && judgeScore >= 4; }
    }

    // ---- deterministic checks live in plain static methods: unit-testable without any LLM ----
    public static boolean toolOk(EvalCase c, List<String> toolsCalled) {
        return c.expectedTool() == null ? toolsCalled.isEmpty() : toolsCalled.contains(c.expectedTool());
    }

    public static boolean contentOk(EvalCase c, String answer) {
        String a = answer.toLowerCase();
        return c.mustContain().stream().allMatch(s -> a.contains(s.toLowerCase()))
                && c.mustNotContain().stream().noneMatch(s -> a.contains(s.toLowerCase()));
    }

    public static void run() {
        ChatModel model = Models.chat();
        Judge judge = AiServices.create(Judge.class, model);

        int passed = 0;
        var summary = new StringBuilder();
        for (EvalCase c : DATASET) {
            // Fresh agent per case => no memory bleed between cases (important for reproducible evals).
            Lesson04_Tools.SupportAgent agent = Lesson04_Tools.buildAgent(new Bookstore());
            Result<String> r = agent.chat(c.question());
            List<String> tools = r.toolExecutions().stream().map(t -> t.request().name()).toList();

            boolean toolOk = toolOk(c, tools);
            boolean contentOk = contentOk(c, r.content());
            Verdict v = judge.grade(c.question(), c.referenceFacts(), r.content());
            CaseResult res = new CaseResult(c, r.content(), toolOk, contentOk, v.score(), v.reasoning());
            if (res.passed()) passed++;

            String result = res.passed() ? "PASS" : "FAIL";
            int number = DATASET.indexOf(c) + 1;
            summary.append("  %d. %s  %s%n".formatted(number, result, c.question()));

            System.out.println("\n" + "=".repeat(70));
            System.out.printf("TEST %d of %d: %s%n", number, DATASET.size(), result);
            System.out.println("=".repeat(70));
            System.out.println("Question:\n" + indent(c.question()));
            System.out.println("\nAnswer:\n" + indent(r.content()));
            System.out.println("\nChecks:");
            System.out.printf("  Tool     %-4s  called: %s, expected: %s%n", toolOk ? "OK" : "FAIL",
                    tools.isEmpty() ? "none" : String.join(", ", tools),
                    c.expectedTool() == null ? "none" : c.expectedTool());
            System.out.printf("  Content  %-4s%n", contentOk ? "OK" : "FAIL");
            System.out.printf("  Judge    %-4s  score %d of 5 (needs 4)%n", v.score() >= 4 ? "OK" : "FAIL", v.score());
            System.out.println("\nJudge's reason:\n" + indent(v.reasoning()));
        }
        System.out.println("\n" + "=".repeat(70));
        System.out.printf("SUMMARY: %d of %d passed%n%s", passed, DATASET.size(), summary);
    }

    /** Drops blank lines, wraps long lines at about 68 characters and indents every line by two spaces. */
    private static String indent(String text) {
        return text.lines()
                .filter(line -> !line.isBlank())
                .map(line -> line.strip().replaceAll("(.{1,68})(\\s+|$)", "$1\n").stripTrailing())
                .flatMap(String::lines)
                .map(line -> "  " + line)
                .collect(Collectors.joining("\n"));
    }

    public static void main(String[] args) { run(); }
}
