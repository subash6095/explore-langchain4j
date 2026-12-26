package learn;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import learn.shared.Models;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * LESSON 11 — Persistent chat memory: survive a restart.
 *
 * ChatMemory decides WHAT to keep (Lesson 3). ChatMemoryStore decides WHERE it is kept.
 * The store has three methods; implement them over files, Redis, a database... Here: one JSON file per id.
 * Run this lesson twice: the second run already knows you.
 */
public class Lesson11_PersistentMemory {

    public static class FileChatMemoryStore implements ChatMemoryStore {
        private final Path dir;

        public FileChatMemoryStore(Path dir) { this.dir = dir; }

        @Override
        public List<ChatMessage> getMessages(Object memoryId) {
            try {
                Path file = file(memoryId);
                return Files.exists(file)
                        ? ChatMessageDeserializer.messagesFromJson(Files.readString(file))
                        : List.of();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void updateMessages(Object memoryId, List<ChatMessage> messages) {   // gets the WHOLE list
            try {
                Files.createDirectories(dir);
                Files.writeString(file(memoryId), ChatMessageSerializer.messagesToJson(messages));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void deleteMessages(Object memoryId) {
            try {
                Files.deleteIfExists(file(memoryId));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        /** The id becomes a file name, so allow only safe characters (no "../" tricks). */
        private Path file(Object memoryId) {
            String id = memoryId.toString();
            if (!id.matches("[A-Za-z0-9_-]+")) throw new IllegalArgumentException("Unsafe memory id: " + id);
            return dir.resolve(id + ".json");
        }
    }

    interface Assistant {
        @SystemMessage("You are PageTurner's friendly support assistant. Be brief.")
        String chat(@MemoryId String customerId, @UserMessage String message);
    }

    static Assistant build(ChatMemoryStore store) {
        return AiServices.builder(Assistant.class)
                .chatModel(Models.chat())
                .chatMemoryProvider(id -> MessageWindowChatMemory.builder()
                        .id(id)
                        .maxMessages(10)
                        .chatMemoryStore(store)
                        .build())
                .build();
    }

    public static void run() {
        var store = new FileChatMemoryStore(Path.of(".chat-memory"));
        System.out.println("messages saved by earlier runs: " + store.getMessages("carol").size());

        System.out.println(build(store).chat("carol", "My name is Carol and my favourite genre is mystery."));
        // A brand new assistant object stands in for a restarted application.
        System.out.println(build(store).chat("carol", "What is my name and favourite genre?"));

        System.out.println("history is in .chat-memory/carol.json (delete the file to forget)");
    }

    public static void main(String[] args) { run(); }
}
