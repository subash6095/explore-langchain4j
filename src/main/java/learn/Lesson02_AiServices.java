package learn;

import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import learn.shared.Models;

/**
 * LESSON 2 — AI Services: declare an interface, LangChain4j implements it.
 *
 * You write the *what* (a Java interface with annotations); the library writes the *how*
 * (prompt templating, calling the model, parsing the reply into your Java type).
 * Return a record/enum/List/etc. and you get STRUCTURED OUTPUT — the library asks the model for
 * JSON matching the type and deserialises it for you.
 */
public class Lesson02_AiServices {

    public enum Category { ORDER_STATUS, REFUND, PRODUCT_QUESTION, SHIPPING_POLICY, OTHER }

    public enum Urgency { LOW, MEDIUM, HIGH }

    /** Plain Java record = the schema the LLM must fill in. Field names matter: they are sent to the model. */
    public record TicketTriage(Category category, Urgency urgency, String oneLineSummary) {}

    interface TriageService {

        @SystemMessage("You triage customer support tickets for an online bookstore.")
        @UserMessage("Triage this ticket: {{ticket}}")   // {{ticket}} is filled from @V("ticket")
        TicketTriage triage(@V("ticket") String ticket);

        // Same idea, different return type: a plain String, with a template-level system prompt.
        @SystemMessage("You translate text to {{language}}. Output only the translation.")
        String translate(@V("language") String language, @UserMessage String text);
    }

    public static void run() {
        TriageService service = AiServices.create(TriageService.class, Models.chat());

        TicketTriage t = service.triage("My order A-1002 has been 'processing' for a week and I need it for an exam tomorrow!!");
        System.out.println(t);                       // a real Java object, not a string
        System.out.println("category=" + t.category() + " urgency=" + t.urgency());

        System.out.println(service.translate("German", "Your refund will arrive within 5 business days."));
    }

    public static void main(String[] args) { run(); }
}
