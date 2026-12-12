package com.shopsphere.ai;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * In-memory vector index backed by the knowledge_chunks table (loaded at startup and after every change).
 * Vectors are L2-normalised, so cosine similarity is just a dot product. A linear scan is more than fast
 * enough for tens of thousands of chunks; swap in pgvector/Qdrant/etc. if you ever outgrow it.
 */
@Component
public class VectorStore {
    private static final Logger log = LoggerFactory.getLogger(VectorStore.class);

    public record Entry(Long id, KnowledgeChunk.SourceType type, String sourceName, Long refId,
                        int chunkIndex, String content, float[] vector) {}

    public record Hit(Entry entry, double score) {}

    private final KnowledgeChunkRepository repo;
    private final EmbeddingService embeddings;
    private volatile List<Entry> entries = List.of();

    public VectorStore(KnowledgeChunkRepository repo, EmbeddingService embeddings) {
        this.repo = repo;
        this.embeddings = embeddings;
    }

    public synchronized void reload() {
        String provider = embeddings.provider();
        List<Entry> loaded = new ArrayList<>();
        for (KnowledgeChunk c : repo.findAll()) {
            if (c.getEmbedding() == null || !provider.equals(c.getProvider())) {
                continue; // stale vector from another model; re-embedded at next startup
            }
            loaded.add(new Entry(c.getId(), c.getSourceType(), c.getSourceName(), c.getRefId(),
                    c.getChunkIndex(), c.getContent(), KnowledgeChunk.decode(c.getEmbedding())));
        }
        entries = List.copyOf(loaded);
        log.info("Vector store ready: {} vectors ({})", loaded.size(), provider);
    }

    public int size() {
        return entries.size();
    }

    public List<Hit> search(float[] query, KnowledgeChunk.SourceType type, int k, double minScore) {
        List<Hit> hits = new ArrayList<>();
        for (Entry e : entries) {
            if (e.type() != type || e.vector().length != query.length) {
                continue;
            }
            double score = 0;
            float[] v = e.vector();
            for (int i = 0; i < v.length; i++) {
                score += (double) query[i] * v[i];
            }
            if (score >= minScore) {
                hits.add(new Hit(e, score));
            }
        }
        hits.sort((a, b) -> Double.compare(b.score(), a.score()));
        return hits.size() > k ? new ArrayList<>(hits.subList(0, k)) : hits;
    }

    public List<Hit> searchText(String query, KnowledgeChunk.SourceType type, int k, double minScore) {
        return search(embeddings.embed(query), type, k, minScore);
    }
}
