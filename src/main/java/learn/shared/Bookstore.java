package learn.shared;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** The "backend" of our running example: PageTurner, a tiny online bookstore. In-memory on purpose. */
public final class Bookstore {

    public record Book(String isbn, String title, String author, double price, int stock) {}

    public record Order(String id, String customer, String isbn, String status, double total) {}

    private final Map<String, Book> books = new ConcurrentHashMap<>();
    private final Map<String, Order> orders = new ConcurrentHashMap<>();

    public Bookstore() {
        add(new Book("111", "Effective Java", "Joshua Bloch", 45.00, 12));
        add(new Book("222", "Clean Code", "Robert C. Martin", 38.50, 0));
        add(new Book("333", "Designing Data-Intensive Applications", "Martin Kleppmann", 52.00, 5));
        orders.put("A-1001", new Order("A-1001", "alice", "111", "SHIPPED", 45.00));
        orders.put("A-1002", new Order("A-1002", "alice", "222", "PROCESSING", 38.50));
        orders.put("B-2001", new Order("B-2001", "bob", "333", "DELIVERED", 52.00));
    }

    private void add(Book b) { books.put(b.isbn(), b); }

    public List<Book> search(String text) {
        String t = text.toLowerCase();
        return books.values().stream()
                .filter(b -> b.title().toLowerCase().contains(t) || b.author().toLowerCase().contains(t))
                .toList();
    }

    public Optional<Order> order(String id) { return Optional.ofNullable(orders.get(id)); }

    public Order refund(String id) {
        Order o = orders.get(id);
        Order refunded = new Order(o.id(), o.customer(), o.isbn(), "REFUNDED", o.total());
        orders.put(id, refunded);
        return refunded;
    }
}
