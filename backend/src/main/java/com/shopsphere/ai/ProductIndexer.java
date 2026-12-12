package com.shopsphere.ai;

import com.shopsphere.common.Hashing;
import com.shopsphere.product.Product;
import com.shopsphere.product.ProductRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps one embedding per product so the chatbot and "smart search" can find products by meaning. */
@Service
public class ProductIndexer {
    private static final Logger log = LoggerFactory.getLogger(ProductIndexer.class);

    private final ProductRepository products;
    private final KnowledgeChunkRepository repo;
    private final EmbeddingService embeddings;

    public ProductIndexer(ProductRepository products, KnowledgeChunkRepository repo, EmbeddingService embeddings) {
        this.products = products;
        this.repo = repo;
        this.embeddings = embeddings;
    }

    @Transactional
    public void sync() {
        Map<Long, KnowledgeChunk> existing = new HashMap<>();
        for (KnowledgeChunk c : repo.findBySourceType(KnowledgeChunk.SourceType.PRODUCT)) {
            existing.put(c.getRefId(), c);
        }

        List<Product> changed = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        List<String> hashes = new ArrayList<>();
        List<KnowledgeChunk> targets = new ArrayList<>();

        for (Product p : products.findAll()) {
            String text = describe(p);
            String hash = Hashing.sha256Hex(text);
            KnowledgeChunk current = existing.remove(p.getId());
            if (current != null && hash.equals(current.getFileHash())) {
                continue;
            }
            changed.add(p);
            texts.add(text);
            hashes.add(hash);
            targets.add(current);
        }

        if (!changed.isEmpty()) {
            List<float[]> vectors = embeddings.embedAll(texts);
            String provider = embeddings.provider(); // read AFTER embedding (may have fallen back to offline mode)
            List<KnowledgeChunk> toSave = new ArrayList<>();
            for (int i = 0; i < changed.size(); i++) {
                Product p = changed.get(i);
                KnowledgeChunk c = targets.get(i) != null ? targets.get(i) : new KnowledgeChunk();
                c.setSourceType(KnowledgeChunk.SourceType.PRODUCT);
                c.setSourceName("product:" + p.getId());
                c.setRefId(p.getId());
                c.setChunkIndex(0);
                c.setContent(texts.get(i));
                c.setEmbedding(KnowledgeChunk.encode(vectors.get(i)));
                c.setProvider(provider);
                c.setFileHash(hashes.get(i));
                toSave.add(c);
            }
            repo.saveAll(toSave);
            log.info("Indexed {} product(s) for AI search", toSave.size());
        }

        if (!existing.isEmpty()) { // products that no longer exist
            repo.deleteAll(existing.values());
        }
    }

    private static String describe(Product p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.getName()).append(". Category: ").append(p.getCategory());
        if (p.getBrand() != null) {
            sb.append(". Brand: ").append(p.getBrand());
        }
        if (p.getDescription() != null) {
            sb.append(". ").append(p.getDescription());
        }
        return sb.toString();
    }
}
