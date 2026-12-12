# Architecture

```
Browser (React)  --/api-->  Spring Boot  --JDBC-->  MySQL
                               |                      (users, products, orders, knowledge_chunks + vectors)
                               +--HTTPS-->  OpenAI-compatible API (embeddings + chat)
```

## Chat request flow (RAG)

1. `POST /api/chat` -> `ChatController` (rate limit) -> `ChatService`
2. Question embedded by `EmbeddingService` (OpenAI, or local hashed embedding when no key)
3. `VectorStore` returns the top document chunks and products by cosine similarity
4. Live product rows and the user's recent orders are added to the context
5. `OpenAiClient.chat` produces the answer; on failure or without a key, the best passage is returned

## Indexing flow (startup)

`AiBootstrap` -> `KnowledgeService.ingestPdf` (PDFBox -> chunks -> embeddings -> `knowledge_chunks`)
-> `ProductIndexer.sync` -> `KnowledgeService.reembedStale` -> `VectorStore.reload`
