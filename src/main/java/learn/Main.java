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
            default -> System.out.println("""
                    Usage: pass a lesson number 1-8
                      1 Basic chat        5 RAG
                      2 AI Services       6 Guardrails
                      3 Memory            7 Orchestration
                      4 Tool calling      8 Evaluation
                    Add -Dtrace=true to see every LLM request/response.""");
        }
    }
}
