package learn;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import learn.shared.Policies;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * LESSON 12 — Real documents and a real vector database.
 *
 * Lesson 5 embedded a Java String into memory. Here the same RAG ingestion does it "properly":
 *   PDF file -> DocumentParser (extracts text) -> split -> embed -> PostgreSQL + pgvector
 *
 * Only two things changed: how the Document is loaded and which EmbeddingStore is used.
 * No chat model and no API key: this lesson is about storage and search.
 *
 * Needs the database (once):
 *   docker run -d --name pageturner-pgvector -p 5433:5432 -e POSTGRES_PASSWORD=learn pgvector/pgvector:pg16
 */
public class Lesson12_DocumentsAndVectorDb {

    public static void run() {
        Path pdf = writeSamplePdf(Path.of("target", "docs", "policies.pdf"));
        Document document = FileSystemDocumentLoader.loadDocument(pdf, new ApachePdfBoxDocumentParser());
        System.out.println("loaded " + pdf + " (" + document.text().length() + " characters)");

        EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();
        EmbeddingStore<TextSegment> store = connect(embeddingModel.dimension());

        EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(200, 20))
                .embeddingModel(embeddingModel)
                .embeddingStore(store)
                .build()
                .ingest(document);

        String question = "Can I send a book back?";   // note: none of these words need to appear in the text
        var request = EmbeddingSearchRequest.builder()
                .queryEmbedding(embeddingModel.embed(question).content())
                .maxResults(2)
                .build();

        System.out.println("\nQ: " + question);
        store.search(request).matches().forEach(m -> System.out.printf("  score=%.2f  file=%s%n  %s%n",
                m.score(),
                m.embedded().metadata().getString(Document.FILE_NAME),
                m.embedded().text().replaceAll("\\s+", " ")));
    }

    private static EmbeddingStore<TextSegment> connect(int dimension) {
        try {
            return PgVectorEmbeddingStore.builder()
                    .host("localhost").port(5433)
                    .database("postgres").user("postgres").password("learn")   // throwaway local database
                    .table("pageturner_policies")
                    .dimension(dimension)           // must equal the embedding model's vector size
                    .dropTableFirst(true)           // lesson only: avoids duplicate rows on every run
                    .build();
        } catch (RuntimeException e) {
            throw new IllegalStateException("Cannot reach PostgreSQL on localhost:5433. Start it with: docker run -d "
                    + "--name pageturner-pgvector -p 5433:5432 -e POSTGRES_PASSWORD=learn pgvector/pgvector:pg16", e);
        }
    }

    /** Creates a small PDF at runtime, so the repository holds no binary files. */
    private static Path writeSamplePdf(Path file) {
        try (var pdf = new PDDocument()) {
            var page = new PDPage();
            pdf.addPage(page);
            try (var content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                content.setLeading(15);
                content.newLineAtOffset(50, 740);
                for (String line : Policies.TEXT.split("\n")) {
                    content.showText(line);
                    content.newLine();
                }
                content.endText();
            }
            Files.createDirectories(file.getParent());
            pdf.save(file.toFile());
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void main(String[] args) { run(); }
}
