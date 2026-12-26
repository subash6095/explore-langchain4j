package learn.spring;

import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OrderTools {

    private final Map<String, String> orders = Map.of("A-1001", "SHIPPED", "A-1002", "PROCESSING");

    @Tool("Look up the status of a customer order by its id, for example A-1001.")
    public String getOrderStatus(String orderId) {
        return orders.getOrDefault(orderId, "No order with id " + orderId);
    }
}
