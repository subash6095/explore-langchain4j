package learn.shared;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * Plain Java methods exposed to the LLM. The @Tool description and @P parameter descriptions are
 * what the model reads to decide WHEN and HOW to call them — write them like API docs for a colleague.
 */
public class BookstoreTools {

    private final Bookstore store;

    public BookstoreTools(Bookstore store) { this.store = store; }

    @Tool("Search the catalogue by part of a title or author name. Returns matching books with price and stock.")
    public String searchBooks(@P("part of the title or the author's name") String query) {
        List<Bookstore.Book> hits = store.search(query);
        if (hits.isEmpty()) return "No books found for '" + query + "'.";
        return hits.stream()
                .map(b -> "%s by %s - $%.2f - %s".formatted(b.title(), b.author(), b.price(),
                        b.stock() > 0 ? b.stock() + " in stock" : "OUT OF STOCK"))
                .reduce((a, b) -> a + "\n" + b).orElseThrow();
    }

    @Tool("Look up the status of a customer order by its id, for example A-1001.")
    public String getOrderStatus(@P("order id such as A-1001") String orderId) {
        return store.order(orderId)
                .map(o -> "Order %s: status=%s, total=$%.2f".formatted(o.id(), o.status(), o.total()))
                .orElse("No order with id " + orderId);
    }

    @Tool("Issue a refund for an order. Only call this after the customer clearly asked for a refund.")
    public String issueRefund(@P("order id such as A-1001") String orderId,
                              @P("refund amount in US dollars") double amount) {
        if (store.order(orderId).isEmpty()) return "No order with id " + orderId;
        var o = store.refund(orderId);
        return "Refunded $%.2f for order %s (status now %s)".formatted(amount, o.id(), o.status());
    }
}
