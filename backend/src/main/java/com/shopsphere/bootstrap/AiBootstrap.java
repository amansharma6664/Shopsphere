package com.shopsphere.bootstrap;

import com.shopsphere.ai.EmbeddingService;
import com.shopsphere.ai.KnowledgeService;
import com.shopsphere.ai.OpenAiClient;
import com.shopsphere.ai.ProductIndexer;
import com.shopsphere.ai.VectorStore;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/**
 * On every start: index the PDFs in src/main/resources/knowledge, index the products, re-embed anything
 * created with a different AI provider, then load the vectors into memory. Unchanged files are skipped,
 * so restarts are fast and cost nothing. Failures never stop the web server from starting.
 */
@Component
@Order(2)
public class AiBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AiBootstrap.class);

    private final KnowledgeService knowledge;
    private final ProductIndexer productIndexer;
    private final VectorStore store;
    private final EmbeddingService embeddings;
    private final OpenAiClient openAi;

    public AiBootstrap(KnowledgeService knowledge, ProductIndexer productIndexer, VectorStore store,
                       EmbeddingService embeddings, OpenAiClient openAi) {
        this.knowledge = knowledge;
        this.productIndexer = productIndexer;
        this.store = store;
        this.embeddings = embeddings;
        this.openAi = openAi;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (openAi.isConfigured()) {
            log.info("AI: OpenAI-compatible API enabled (embeddings: {})", embeddings.provider());
        } else {
            log.warn("AI: OPENAI_API_KEY not set -> offline mode (local embeddings, retrieval-only answers). "
                    + "Set OPENAI_API_KEY to enable full AI answers.");
        }

        try {
            Resource[] pdfs = new PathMatchingResourcePatternResolver().getResources("classpath*:knowledge/*.pdf");
            for (Resource pdf : pdfs) {
                String name = pdf.getFilename();
                if (name == null) {
                    continue;
                }
                try (InputStream in = pdf.getInputStream()) {
                    int chunks = knowledge.ingestPdf(name, in.readAllBytes());
                    log.info("Knowledge base: {} ({} chunks)", name, chunks);
                } catch (Exception e) {
                    log.warn("Could not index {}: {}", name, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("Could not scan knowledge PDFs: {}", e.getMessage());
        }

        try {
            productIndexer.sync();
        } catch (Exception e) {
            log.warn("Could not index products: {}", e.getMessage());
        }

        try {
            knowledge.reembedStale();
        } catch (Exception e) {
            log.warn("Could not re-embed older chunks: {}", e.getMessage());
        }

        store.reload();
    }
}
