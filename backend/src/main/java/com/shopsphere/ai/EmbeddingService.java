package com.shopsphere.ai;

import com.shopsphere.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientResponseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Turns text into vectors.
 *  - With OPENAI_API_KEY set: uses the OpenAI embeddings API (best quality).
 *  - Without a key: uses a small built-in "hashed bag-of-words" embedding, so search and the chatbot
 *    still work offline for demos. Switching provider later re-embeds everything automatically.
 */
@Service
public class EmbeddingService {
    private static final int LOCAL_DIM = 2048;
    private static final int BATCH = 64;
    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "is", "are", "was", "were", "be", "to", "of", "and", "or", "in", "on", "for", "with",
            "at", "by", "from", "it", "this", "that", "do", "does", "can", "i", "you", "my", "me", "we", "our",
            "your", "what", "how", "about", "please", "have", "has", "get", "any", "will", "if", "so", "as");

    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);

    private final OpenAiClient openAi;
    private final AppProperties.Ai cfg;
    /** Set when the AI provider rejects us (bad key, no credit, rate limit). Cleared by restarting the app. */
    private volatile boolean degraded = false;

    public EmbeddingService(OpenAiClient openAi, AppProperties props) {
        this.openAi = openAi;
        this.cfg = props.ai();
    }

    /** True when real OpenAI calls are configured and currently working. */
    public boolean usingOpenAi() {
        return openAi.isConfigured() && !degraded;
    }

    public String provider() {
        return usingOpenAi() ? "openai:" + cfg.embeddingModel() : "local-hash-v1";
    }

    /** Minimum cosine similarity for a chunk to count as relevant. */
    public double minScore() {
        return usingOpenAi() ? 0.25 : 0.12;
    }

    public float[] embed(String text) {
        String clipped = text.length() > 2000 ? text.substring(0, 2000) : text;
        return embedAll(List.of(clipped)).get(0);
    }

    public List<float[]> embedAll(List<String> texts) {
        List<float[]> out = new ArrayList<>();
        if (texts.isEmpty()) {
            return out;
        }
        if (!usingOpenAi()) {
            return localAll(texts);
        }
        try {
            for (int i = 0; i < texts.size(); i += BATCH) {
                List<String> part = texts.subList(i, Math.min(i + BATCH, texts.size()));
                for (float[] v : openAi.embed(part)) {
                    out.add(normalize(v));
                }
            }
            return out;
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 401 || status == 402 || status == 403 || status == 429) {
                degraded = true;
                log.warn("AI provider refused the request (HTTP {} - check OPENAI_API_KEY / credit). "
                        + "Switching to offline embeddings until the app is restarted.", status);
                return localAll(texts);
            }
            throw e;
        }
    }

    private static List<float[]> localAll(List<String> texts) {
        List<float[]> out = new ArrayList<>();
        for (String t : texts) {
            out.add(localEmbed(t));
        }
        return out;
    }

    static float[] localEmbed(String text) {
        float[] v = new float[LOCAL_DIM];
        List<String> tokens = tokenize(text);
        for (int i = 0; i < tokens.size(); i++) {
            v[bucket(tokens.get(i))] += 1f;
            if (i + 1 < tokens.size()) {
                v[bucket(tokens.get(i) + "_" + tokens.get(i + 1))] += 0.5f;
            }
        }
        return normalize(v);
    }

    private static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{M}\\p{N}]+")) {
            if (raw.length() < 2 || STOP_WORDS.contains(raw)) {
                continue;
            }
            String t = raw;
            if (t.length() > 3 && t.endsWith("s") && !t.endsWith("ss")) {
                t = t.substring(0, t.length() - 1); // very light stemming: "returns" -> "return"
            }
            tokens.add(t);
        }
        return tokens;
    }

    private static int bucket(String token) {
        int h = 0x811c9dc5; // FNV-1a
        for (int i = 0; i < token.length(); i++) {
            h ^= token.charAt(i);
            h *= 16777619;
        }
        return Math.floorMod(h, LOCAL_DIM);
    }

    static float[] normalize(float[] v) {
        double sum = 0;
        for (float x : v) {
            sum += (double) x * x;
        }
        if (sum == 0) {
            return v;
        }
        float inv = (float) (1.0 / Math.sqrt(sum));
        float[] out = new float[v.length];
        for (int i = 0; i < v.length; i++) {
            out[i] = v[i] * inv;
        }
        return out;
    }
}
