package learn;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import learn.shared.Models;

/**
 * LESSON 3 — Chat memory.
 *
 * LLMs are stateless, so "memory" = re-sending previous messages on every call. ChatMemory stores them
 * and decides what to evict when the conversation gets long (here: keep the last N messages).
 * A ChatMemoryProvider gives each @MemoryId (e.g. a user/session id) its OWN isolated memory.
 * For production, swap the default in-memory store for a persistent ChatMemoryStore (Redis, DB...).
 */
public class Lesson03_Memory {

    interface Assistant {
        @SystemMessage("You are PageTurner's friendly support assistant. Be brief.")
        String chat(@MemoryId String customerId, @UserMessage String message);
    }

    public static void run() {
        Assistant assistant = AiServices.builder(Assistant.class)
                .chatModel(Models.chat())
                .chatMemoryProvider(id -> MessageWindowChatMemory.withMaxMessages(10))
                .build();

        System.out.println("alice> My name is Alice and I love Java books.");
        System.out.println(assistant.chat("alice", "My name is Alice and I love Java books."));

        System.out.println("\nbob> My name is Bob.");
        System.out.println(assistant.chat("bob", "My name is Bob."));

        System.out.println("\nalice> What's my name and what do I like?");
        System.out.println(assistant.chat("alice", "What's my name and what do I like?"));   // remembers

        System.out.println("\nbob> What do I like?");
        System.out.println(assistant.chat("bob", "What do I like?"));                         // isolated from Alice
    }

    public static void main(String[] args) { run(); }
}
