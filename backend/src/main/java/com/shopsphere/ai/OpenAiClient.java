package com.shopsphere.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.shopsphere.config.AppProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Minimal client for the OpenAI REST API (also works with any OpenAI-compatible server:
 * Groq, OpenRouter, Together, Ollama, LM Studio ... just change OPENAI_BASE_URL).
 */
@Component
public class OpenAiClient {
    private final AppProperties.Ai cfg;
    private final RestClient http;

    public OpenAiClient(AppProperties props, RestClient.Builder builder) {
        this.cfg = props.ai();
        String base = cfg.baseUrl().endsWith("/") ? cfg.baseUrl().substring(0, cfg.baseUrl().length() - 1) : cfg.baseUrl();
        this.http = builder
                .baseUrl(base)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + (cfg.apiKey() == null ? "" : cfg.apiKey().trim()))
                .build();
    }

    public boolean isConfigured() {
        return cfg.apiKey() != null && !cfg.apiKey().isBlank();
    }

    /** Returns one embedding per input text, in the same order. */
    public List<float[]> embed(List<String> inputs) {
        Map<String, Object> body = Map.of("model", cfg.embeddingModel(), "input", inputs);
        JsonNode res = http.post().uri("/embeddings")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        List<float[]> out = new ArrayList<>();
        if (res == null || !res.has("data")) {
            throw new IllegalStateException("Embedding response had no data");
        }
        for (JsonNode item : res.get("data")) {
            JsonNode e = item.get("embedding");
            float[] v = new float[e.size()];
            for (int i = 0; i < v.length; i++) {
                v[i] = (float) e.get(i).asDouble();
            }
            out.add(v);
        }
        return out;
    }

    /** messages: list of {"role": "...", "content": "..."} maps. Returns the assistant's reply text. */
    public String chat(List<Map<String, String>> messages) {
        Map<String, Object> body = Map.of("model", cfg.chatModel(), "messages", messages);
        JsonNode res = http.post().uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        if (res == null) {
            return "";
        }
        return res.path("choices").path(0).path("message").path("content").asText("");
    }
}
