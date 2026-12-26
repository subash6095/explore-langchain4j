package learn;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import learn.shared.BookstoreMcpServer;
import learn.shared.Models;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * LESSON 10 — MCP (Model Context Protocol): use tools that live in ANOTHER program.
 *
 *   Lesson 4:  agent ── @Tool Java method in the same program
 *   Lesson 10: agent ── MCP client ── (stdin/stdout or HTTP) ── MCP server, any language, any owner
 *
 * The client asks the server which tools it has, and McpToolProvider offers them to the model.
 * Our server is learn/shared/BookstoreMcpServer. To use a public one instead, change the command, e.g. on
 * Windows: List.of("cmd", "/c", "npx", "-y", "@modelcontextprotocol/server-everything")
 *
 * Only connect servers you trust: their tool descriptions go into your prompt, and their code runs.
 */
public class Lesson10_Mcp {

    interface Agent {
        @SystemMessage("You are PageTurner's support agent. Use tools for real data. Be concise.")
        Result<String> chat(String message);
    }

    public static void run() {
        var transport = new StdioMcpTransport.Builder()
                .command(serverCommand())                   // starts the server as a child process
                .build();

        // try-with-resources closes the client, which also stops the server process
        try (McpClient client = new DefaultMcpClient.Builder().transport(transport).build()) {
            client.listTools().forEach(t -> System.out.println("server offers: " + t.name() + " - " + t.description()));

            Agent agent = AiServices.builder(Agent.class)
                    .chatModel(Models.chat())
                    .toolProvider(McpToolProvider.builder().mcpClients(client).build())
                    .build();

            Result<String> r = agent.chat("Where is order A-1001?");
            r.toolExecutions().forEach(t -> System.out.println("[mcp tool] " + t.request().name() + " -> " + t.result()));
            System.out.println("agent> " + r.content());
        } catch (Exception e) {
            throw new IllegalStateException("MCP lesson failed", e);
        }
    }

    /** "java -cp ... BookstoreMcpServer", with the server class and Jackson on the classpath. */
    private static List<String> serverCommand() {
        String classpath = Stream.of(BookstoreMcpServer.class, ObjectMapper.class, JsonFactory.class, JsonProperty.class)
                .map(Lesson10_Mcp::locationOf)
                .collect(Collectors.joining(File.pathSeparator));
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return List.of(java, "-cp", classpath, BookstoreMcpServer.class.getName());
    }

    private static String locationOf(Class<?> type) {
        try {
            return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void main(String[] args) { run(); }
}
