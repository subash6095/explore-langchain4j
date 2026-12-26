package learn;

/** Run one lesson:  mvn -q compile exec:java -Dexec.mainClass=learn.Main -Dexec.args=4   (or see README). */
public class Main {
    public static void main(String[] args) {
        String which = args.length > 0 ? args[0] : "";
        switch (which) {
            case "1" -> Lesson01_BasicChat.run();
            case "2" -> Lesson02_AiServices.run();
            case "3" -> Lesson03_Memory.run();
            case "4" -> Lesson04_Tools.run();
            case "5" -> Lesson05_Rag.run();
            case "6" -> Lesson06_Guardrails.run();
            case "7" -> Lesson07_Orchestration.run();
            case "8" -> Lesson08_Evaluation.run();
            case "9" -> Lesson09_Streaming.run();
            case "10" -> Lesson10_Mcp.run();
            case "11" -> Lesson11_PersistentMemory.run();
            case "12" -> Lesson12_DocumentsAndVectorDb.run();
            case "13" -> Lesson13_AdvancedRag.run();
            case "14" -> Lesson14_AgenticModule.run();
            case "15" -> Lesson15_ObservabilityAndErrors.run();
            case "16" -> Lesson16_Images.run();
            case "17" -> Lesson17_Moderation.run();
            default -> System.out.println("""
                    Usage: pass a lesson number 1-17
                       1 Basic chat          10 MCP
                       2 AI Services         11 Persistent memory
                       3 Memory              12 Documents + pgvector
                       4 Tool calling        13 Advanced RAG
                       5 RAG                 14 Agentic module
                       6 Guardrails          15 Observability + errors
                       7 Orchestration       16 Images
                       8 Evaluation          17 Moderation
                       9 Streaming
                    Lesson 18 (Spring Boot) is a separate project: see spring-boot-app/.
                    Add -Dtrace=true to see every LLM request/response.""");
        }
    }
}
