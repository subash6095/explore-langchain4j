package learn.shared;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * A tiny MCP server, used by Lesson 10. It runs as a SEPARATE PROCESS and knows nothing about LangChain4j.
 *
 * MCP over stdio = one JSON-RPC message per line: requests arrive on stdin, replies leave on stdout.
 * (So nothing else may be printed to stdout.) Real projects use an MCP SDK; this one is written by hand
 * so you can see what travels over the wire.
 */
public final class BookstoreMcpServer {

    private static final ObjectMapper JSON = new ObjectMapper();

    private BookstoreMcpServer() {}

    public static void main(String[] args) throws IOException {
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        var store = new Bookstore();

        for (String line; (line = in.readLine()) != null; ) {
            JsonNode request = JSON.readTree(line);
            if (!request.has("id")) continue;               // a notification: no reply expected

            ObjectNode reply = JSON.createObjectNode().put("jsonrpc", "2.0");
            reply.set("id", request.get("id"));
            switch (request.path("method").asText()) {
                case "initialize" -> {
                    ObjectNode result = reply.putObject("result")
                            .put("protocolVersion", request.path("params").path("protocolVersion").asText());
                    result.putObject("capabilities").putObject("tools");
                    result.putObject("serverInfo").put("name", "pageturner").put("version", "1.0");
                }
                case "tools/list" -> {
                    ObjectNode tool = reply.putObject("result").putArray("tools").addObject()
                            .put("name", "getOrderStatus")
                            .put("description", "Look up the status of a customer order by its id, for example A-1001.");
                    ObjectNode schema = tool.putObject("inputSchema").put("type", "object");
                    schema.putObject("properties").putObject("orderId").put("type", "string");
                    schema.putArray("required").add("orderId");
                }
                case "tools/call" -> {
                    String id = request.path("params").path("arguments").path("orderId").asText();
                    String text = store.order(id)
                            .map(o -> "Order " + o.id() + ": status=" + o.status())
                            .orElse("No order with id " + id);
                    reply.putObject("result").putArray("content").addObject().put("type", "text").put("text", text);
                }
                case "ping" -> reply.putObject("result");
                default -> reply.putObject("error").put("code", -32601).put("message", "Method not found");
            }
            out.println(JSON.writeValueAsString(reply));
        }
    }
}
