package learn;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import learn.shared.Models;

/**
 * LESSON 1 — The lowest layer: ChatModel + messages.
 *
 * Everything in LangChain4j is built on this. A ChatModel takes a list of messages
 * (System / User / Ai / ToolExecutionResult) and returns a ChatResponse containing an AiMessage,
 * token usage and a finish reason. It is STATELESS: the model remembers nothing between calls.
 */
public class Lesson01_BasicChat {

    public static void run() {
        ChatModel model = Models.chat();

        // 1a. The simplest possible call: String in, String out.
        System.out.println(model.chat("In one sentence: what is an online bookstore's biggest support headache?"));

        // 1b. The real API: explicit messages. SystemMessage = the role/rules, UserMessage = the input.
        ChatRequest request = ChatRequest.builder()
                .messages(
                        SystemMessage.from("You are PageTurner's support bot. Answer in max 15 words."),
                        UserMessage.from("Where is my order?"))
                .build();
        ChatResponse response = model.chat(request);

        System.out.println("\nanswer       : " + response.aiMessage().text());
        System.out.println("token usage  : " + response.tokenUsage());   // input / output / total
        System.out.println("finish reason: " + response.finishReason()); // STOP, LENGTH, TOOL_EXECUTION, ...

        // Everything inside the response:
        System.out.println("\nwhole response : " + response);
        System.out.println("id             : " + response.id());
        System.out.println("model name     : " + response.modelName());
        System.out.println("metadata       : " + response.metadata());
        System.out.println("ai message     : " + response.aiMessage());
        System.out.println("thinking       : " + response.aiMessage().thinking());
        System.out.println("tool requests  : " + response.aiMessage().toolExecutionRequests());
        System.out.println("attributes     : " + response.aiMessage().attributes());

        // 1c. Proof that the model is stateless:
        System.out.println("\nStateless check -> " + model.chat("What did I just ask you?"));
        // It cannot know. Lesson 3 (memory) fixes this by re-sending history for you.
    }

    public static void main(String[] args) { run(); }
}
