package learn;

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import learn.shared.Bookstore;
import learn.shared.BookstoreTools;
import learn.shared.Models;

import java.util.concurrent.CompletableFuture;

/**
 * LESSON 9 — Streaming: show the reply while it is being generated.
 *
 * A ChatModel returns once, with the whole answer. A StreamingChatModel calls you back many times,
 * a few characters at a time. The total time is about the same, but the user sees text much sooner.
 *
 * The call returns IMMEDIATELY, so a console program must wait for completion (here: CompletableFuture).
 * Two levels, same as before: the raw model (A), and an AiService returning TokenStream (B), which
 * still runs tools for you.
 */
public class Lesson09_Streaming {

    interface StreamingAgent {
        @SystemMessage("You are PageTurner's support agent. Use tools for real data. Be concise.")
        TokenStream chat(String message);
    }

    public static void run() {
        StreamingChatModel model = Models.streaming();

        System.out.println("--- A. raw streaming model");
        var done = new CompletableFuture<ChatResponse>();
        model.chat("In two sentences, why do people love reading?", new StreamingChatResponseHandler() {
            @Override public void onPartialResponse(String piece) { print(piece); }
            @Override public void onCompleteResponse(ChatResponse response) { done.complete(response); }
            @Override public void onError(Throwable error) { done.completeExceptionally(error); }
        });
        System.out.println("\n[tokens] " + done.join().tokenUsage().totalTokenCount());   // join() = wait

        System.out.println("\n--- B. AiService with TokenStream and a tool");
        StreamingAgent agent = AiServices.builder(StreamingAgent.class)
                .streamingChatModel(model)
                .tools(new BookstoreTools(new Bookstore()))
                .build();

        var finished = new CompletableFuture<ChatResponse>();
        agent.chat("Where is order A-1001?")
                .onToolExecuted(t -> System.out.println("[tool] " + t.request().name() + " -> " + t.result()))
                .onPartialResponse(Lesson09_Streaming::print)
                .onCompleteResponse(finished::complete)
                .onError(finished::completeExceptionally)
                .start();                                   // nothing happens until start()
        finished.join();
        System.out.println();
    }

    private static void print(String piece) {
        System.out.print(piece);
        System.out.flush();                                 // otherwise the console buffers the pieces
    }

    public static void main(String[] args) { run(); }
}
