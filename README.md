# Learn LangChain4j with one example: PageTurner support bot

One running example, a customer-support assistant for a tiny online bookstore. Each lesson adds one concept
to it. Every lesson is a single small file with the explanation in its header comment. Read the file, run it,
then change something and run it again.

- Java 21, Maven, LangChain4j **1.25.0**
- Any OpenAI-compatible model: OpenAI, or a free local model through Ollama.

## Setup

```powershell
# Option A: OpenAI
$env:OPENAI_API_KEY = "sk-..."

# Option B: local Ollama (free)
$env:OPENAI_API_KEY  = "ollama"
$env:OPENAI_BASE_URL = "http://localhost:11434/v1"
$env:OPENAI_MODEL    = "llama3.1"
```

Maven is not on the PATH here, so the commands call it by its full path. Replace `4` with the lesson number (1-17):

```powershell
& "$HOME\.m2\apache-maven-3.9.9\bin\mvn.cmd" -q compile exec:java "-Dexec.args=4"
& "$HOME\.m2\apache-maven-3.9.9\bin\mvn.cmd" -q compile exec:java "-Dexec.args=4" "-Dtrace=true"   # also prints each LLM request/response
```

Run the offline tests. They need no API key because a scripted fake model plays the LLM:

```powershell
& "$HOME\.m2\apache-maven-3.9.9\bin\mvn.cmd" -q test
```

Optional: to type plain `mvn` in the current terminal session, run
`$env:Path += ";$HOME\.m2\apache-maven-3.9.9\bin"` first.

## The lessons

| # | File | Concept | The one idea to remember |
|---|------|---------|--------------------------|
| 1 | `Lesson01_BasicChat` | `ChatModel`, messages | The model is stateless: messages in, one `AiMessage` out. |
| 2 | `Lesson02_AiServices` | `AiServices`, prompt templates, structured output | Declare a Java interface and the library implements it. Return a record or enum and you get parsed objects. |
| 3 | `Lesson03_Memory` | `ChatMemory`, `@MemoryId` | Memory means re-sending history. A window evicts old messages, and each id gets its own memory. |
| 4 | `Lesson04_Tools` | `@Tool`, `@P`, tool loop | The model *asks* for a tool call. Your Java method runs it. The loop repeats until the model answers in text. |
| 5 | `Lesson05_Rag` | embeddings, vector store, `ContentRetriever` | Tools reach live data. RAG reaches documents. Retrieved chunks go into the prompt, and `Result.sources()` shows which ones. |
| 6 | `Lesson06_Guardrails` | input, output and tool guardrails | Prompts are requests and guardrails are enforcement. Output guardrails can `reprompt` or `retry`. |
| 7 | `Lesson07_Orchestration` | router, supervisor (agents as tools), parallel fan-out | Several small specialists beat one huge agent. Choose between predictable Java control flow and a flexible LLM manager. |
| 8 | `Lesson08_Evaluation` | trajectory checks, content checks, LLM-as-judge | Evaluate on a fixed dataset. Run cheap deterministic checks first, then an LLM grader. |
| 9 | `Lesson09_Streaming` | `StreamingChatModel`, `TokenStream` | The call returns at once and text arrives in pieces, so wait for completion. |
| 10 | `Lesson10_Mcp` | MCP client, `McpToolProvider` | Tools can live in another program. Only connect servers you trust. |
| 11 | `Lesson11_PersistentMemory` | `ChatMemoryStore` | `ChatMemory` decides what to keep, the store decides where. |
| 12 | `Lesson12_DocumentsAndVectorDb` | PDF parsing, pgvector | Swap the loader and the store, and the RAG code stays the same. |
| 13 | `Lesson13_AdvancedRag` | query compression, routing, re-ranking | Improve what is retrieved before blaming the model. |
| 14 | `Lesson14_AgenticModule` | sequence, loop, supervisor agents | L7's patterns as library building blocks. |
| 15 | `Lesson15_ObservabilityAndErrors` | listeners, exceptions, tool errors | Measure every model call, and choose what the model hears when a tool fails. |
| 16 | `Lesson16_Images` | `ImageContent` | A picture can become a Java object. |
| 17 | `Lesson17_Moderation` | `ModerationModel`, `@Moderate` | Flag abusive messages. Fail closed. |
| 18 | `spring-boot-app/` | Spring Boot starters, `@AiService` | Spring wires the model, tools and memory for you. |

### Extra requirements

| Lesson | Needs |
|---|---|
| 12 | Docker: `docker run -d --name pageturner-pgvector -p 5433:5432 -e POSTGRES_PASSWORD=learn pgvector/pgvector:pg16` |
| 16 | A model that accepts images |
| 18 | Port 8081 free |

Run lesson 18 from its own folder (it reads `../.env`):

```powershell
cd spring-boot-app
& "$HOME\.m2\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
# in another terminal:
curl.exe "http://127.0.0.1:8081/chat?session=alice&message=Where+is+order+A-1001"
```

### How the pieces fit

```
                         ┌───────────── Lesson 7: orchestration ─────────────┐
 user ─► InputGuardrail ─► Router/Supervisor ─► specialist AiService ─► ... ─► OutputGuardrail ─► answer
          (L6)                                    │  memory (L3)                    (L6)
                                                  ├─ tools (L4) ── ToolInputGuardrail (L6)
                                                  └─ RAG retriever (L5)
                       Lesson 8 runs the whole thing against a dataset and grades it.
```

## Shared code (`learn/shared`)

- `Models`: builds the `ChatModel` from env vars. It also registers a `ChatModelListener`, the observability hook.
- `Bookstore`: the in-memory "database" of books and orders.
- `BookstoreTools`: the `@Tool` methods (`searchBooks`, `getOrderStatus`, `issueRefund`).
- `BookstoreMcpServer`: the small MCP server that Lesson 10 starts.
- `Policies`: the text used for RAG.

## Things to try (this is where the learning happens)

1. **L2:** add a `Sentiment` field to `TicketTriage`. The model starts filling it in with no other change.
2. **L4:** make a tool's `@Tool` description vague, then watch the model pick the wrong tool. Use `-Dtrace=true`.
3. **L5:** change `minScore` to 0.9, then to 0.1, and watch the answers and sources change.
4. **L6:** the guardrail limit is `$50`. Ask for a `$45` refund and then a `$55` one. Then remove the guardrail and ask the
   agent *politely in the prompt* to cap refunds at $50. A clever user can talk it past the prompt, but not past the code.
5. **L7:** make the supervisor handle a question that needs 2 specialists, and compare it with the router. The router
   can't do that, and the supervisor costs more tokens.
6. **L8:** add 5 more cases, then change the system prompt in L4 and re-run. Did the pass rate go up or down?

## What is not covered here

- Audio, video and image **generation** (`ImageModel`).
- **OpenTelemetry** export; Lesson 15 stops at listeners.
- **Quarkus** integration.
- MCP over HTTP, with authentication.
- Deployment and security for a public endpoint (the Lesson 18 app listens on localhost only).
