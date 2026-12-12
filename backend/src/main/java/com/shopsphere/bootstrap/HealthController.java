package com.shopsphere.bootstrap;

import com.shopsphere.ai.EmbeddingService;
import com.shopsphere.ai.OpenAiClient;
import com.shopsphere.ai.VectorStore;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final OpenAiClient openAi;
    private final EmbeddingService embeddings;
    private final VectorStore store;

    public HealthController(OpenAiClient openAi, EmbeddingService embeddings, VectorStore store) {
        this.openAi = openAi;
        this.embeddings = embeddings;
        this.store = store;
    }

    /** Handy for hosting platforms' health checks and for a quick "is AI on?" look. */
    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "aiChatEnabled", openAi.isConfigured(),
                "embeddingProvider", embeddings.provider(),
                "indexedChunks", store.size());
    }
}
