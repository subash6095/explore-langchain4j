package learn;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.scoring.ScoringModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.content.aggregator.ReRankingContentAggregator;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;
import dev.langchain4j.rag.query.transformer.CompressingQueryTransformer;
import dev.langchain4j.rag.query.transformer.QueryTransformer;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import learn.shared.Models;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * LESSON 13 — Advanced RAG: improve what gets retrieved.
 *
 *   question ─► 1. TRANSFORM ─► 2. ROUTE ─► retrieve ─► 3. RE-RANK ─► prompt
 *
 * 1. Compress: "And express?" means nothing alone. Rewrite it using the chat history.
 * 2. Route:    let the model choose which knowledge source to search.
 * 3. Re-rank:  vector search is fast but rough. Score the few candidates again, more carefully, keep the best.
 * Each step is a separate component of DefaultRetrievalAugmentor, so add only what you need.
 */
public class Lesson13_AdvancedRag {

    interface Agent {
        @SystemMessage("Answer using ONLY the provided information. If it is not there, say you don't know. Be brief.")
        Result<String> chat(String question);
    }

    /** A real system would use a dedicated re-ranking model; a chat model shows the same idea. */
    interface Judge {
        @UserMessage("""
                How well does the passage answer the question? Reply with one integer from 0 (not at all) to 10.
                Question: {{question}}
                Passage: {{passage}}""")
        int score(@V("question") String question, @V("passage") String passage);
    }

    public static class LlmScoringModel implements ScoringModel {
        private final Judge judge;

        public LlmScoringModel(ChatModel model) { this.judge = AiServices.create(Judge.class, model); }

        @Override
        public Response<List<Double>> scoreAll(List<TextSegment> segments, String question) {
            return Response.from(segments.stream()
                    .map(s -> judge.score(question, s.text()) / 10.0)
                    .toList());
        }
    }

    public static void run() {
        ChatModel model = Models.chat();
        EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();

        ContentRetriever policies = retriever(embeddingModel,
                "Standard shipping takes 3 to 5 business days and is free for orders over 40 dollars.",
                "Express shipping takes 1 to 2 business days and costs 12 dollars.",
                "Books can be returned within 30 days of delivery for a full refund.",
                "Gift cards never expire.");
        ContentRetriever catalogue = retriever(embeddingModel,
                "Effective Java by Joshua Bloch teaches best practices for the Java language.",
                "Clean Code by Robert C. Martin is about writing readable, maintainable code.",
                "Designing Data-Intensive Applications by Martin Kleppmann explains databases and distributed systems.");

        var sources = new LinkedHashMap<ContentRetriever, String>();
        sources.put(policies, "store policies: shipping, returns, gift cards");
        sources.put(catalogue, "book descriptions: what each book is about");

        var compressor = new CompressingQueryTransformer(model);
        QueryTransformer showRewrite = (Query query) -> {                 // same transformer, plus a print
            Collection<Query> result = compressor.transform(query);
            result.forEach(q -> System.out.println("   [search query] " + q.text()));
            return result;
        };

        Agent agent = AiServices.builder(Agent.class)
                .chatModel(model)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                .retrievalAugmentor(DefaultRetrievalAugmentor.builder()
                        .queryTransformer(showRewrite)
                        .queryRouter(LanguageModelQueryRouter.builder()
                                .chatModel(model)
                                .retrieverToDescription(sources)
                                .build())
                        .contentAggregator(ReRankingContentAggregator.builder()
                                .scoringModel(new LlmScoringModel(model))
                                .minScore(0.5)
                                .maxResults(2)
                                .build())
                        .build())
                .build();

        for (String question : List.of(
                "How long does standard shipping take?",
                "And express?",                                     // needs step 1
                "Which of your books would help me with databases?")) {   // needs step 2
            System.out.println("\nQ: " + question);
            Result<String> r = agent.chat(question);
            System.out.println("A: " + r.content());
            r.sources().forEach(s -> System.out.println("   [source] " + s.textSegment().text()));
        }
    }

    private static ContentRetriever retriever(EmbeddingModel embeddingModel, String... facts) {
        var store = new InMemoryEmbeddingStore<TextSegment>();
        for (String fact : facts) {
            TextSegment segment = TextSegment.from(fact);
            store.add(embeddingModel.embed(segment).content(), segment);
        }
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(store).embeddingModel(embeddingModel)
                .maxResults(3)                          // fetch a few, let the re-ranker pick
                .build();
    }

    public static void main(String[] args) { run(); }
}
