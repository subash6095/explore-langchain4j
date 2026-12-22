package learn;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import learn.shared.Models;
import learn.shared.Policies;

/**
 * LESSON 5 — RAG (Retrieval-Augmented Generation).
 *
 * Tools answer questions about *live data*. RAG answers questions about *documents* the model never saw.
 *
 *   INGEST (once):  Document -> split into segments -> embed each (text -> vector) -> store in a vector store
 *   QUERY (always): embed the question -> find nearest segments -> paste them into the prompt -> LLM answers
 *
 * Here: an in-process embedding model (no API key, no network after the first model load) and an
 * in-memory vector store. Swap the store for pgvector/Qdrant/etc. in production — the code barely changes.
 */
public class Lesson05_Rag {

    public interface PolicyAgent {
        @SystemMessage("""
                You answer questions about PageTurner policies using ONLY the provided context.
                If the context does not contain the answer, say you don't know.""")
        Result<String> answer(String question);
    }

    public static ContentRetriever buildRetriever() {
        EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();
        InMemoryEmbeddingStore<TextSegment> store = new InMemoryEmbeddingStore<>();

        EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(300, 30))   // ~300 chars per chunk, 30 overlap
                .embeddingModel(embeddingModel)
                .embeddingStore(store)
                .build()
                .ingest(Document.from(Policies.TEXT));

        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(store)
                .embeddingModel(embeddingModel)
                .maxResults(3)      // top-k
                .minScore(0.4)      // ignore weakly related chunks
                .build();
    }

    public static PolicyAgent buildAgent() {
        return AiServices.builder(PolicyAgent.class)
                .chatModel(Models.chat())
                .contentRetriever(buildRetriever())
                .build();
    }

    public static void run() {
        PolicyAgent agent = buildAgent();
        for (String q : new String[]{
                "How long do I have to return a book?",
                "Do you ship to Canada?",
                "Do gift cards expire?",
                "Who won the 2018 world cup?"}) {            // not in the docs -> should say it doesn't know
            Result<String> r = agent.answer(q);
            System.out.println("\nQ: " + q + "\nA: " + r.content());
            r.sources().forEach(s -> System.out.println("   [source] " + s.textSegment().text().replace("\n", " ").strip()));
        }
    }

    public static void main(String[] args) { run(); }
}
