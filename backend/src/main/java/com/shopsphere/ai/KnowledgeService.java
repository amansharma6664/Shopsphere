package com.shopsphere.ai;

import com.shopsphere.common.ApiException;
import com.shopsphere.common.Hashing;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The "R" and the indexing half of RAG: PDF -> text -> chunks -> embeddings -> MySQL. */
@Service
public class KnowledgeService {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);
    private static final int CHUNK_SIZE = 900;
    private static final int CHUNK_OVERLAP = 150;

    public record DocInfo(String name, long chunks) {}

    private final KnowledgeChunkRepository repo;
    private final EmbeddingService embeddings;

    public KnowledgeService(KnowledgeChunkRepository repo, EmbeddingService embeddings) {
        this.repo = repo;
        this.embeddings = embeddings;
    }

    /** Indexes one PDF. Skips work when the same file (by hash) is already indexed. Returns the chunk count. */
    @Transactional
    public int ingestPdf(String filename, byte[] bytes) {
        String hash = Hashing.sha256Hex(Hashing.sha256Hex(bytes) + ":ingest-v2"); // version bump => re-index
        List<KnowledgeChunk> existing = repo.findBySourceTypeAndSourceName(KnowledgeChunk.SourceType.DOCUMENT, filename);
        if (!existing.isEmpty() && existing.stream().allMatch(c -> hash.equals(c.getFileHash()))) {
            return existing.size();
        }

        String text = extractText(bytes);
        if (text.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No readable text found in this PDF (scanned images are not supported)");
        }
        String title = prettyName(filename);
        List<String> chunks = new ArrayList<>();
        for (String c : chunk(text, CHUNK_SIZE, CHUNK_OVERLAP)) {
            chunks.add("[" + title + "] " + c);
        }

        List<float[]> vectors = embeddings.embedAll(chunks); // may throw: nothing has been changed yet
        String provider = embeddings.provider(); // read AFTER embedding (it may have fallen back to offline mode)

        repo.deleteAll(existing);
        List<KnowledgeChunk> rows = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            KnowledgeChunk row = new KnowledgeChunk();
            row.setSourceType(KnowledgeChunk.SourceType.DOCUMENT);
            row.setSourceName(filename);
            row.setChunkIndex(i);
            row.setContent(chunks.get(i));
            row.setEmbedding(KnowledgeChunk.encode(vectors.get(i)));
            row.setProvider(provider);
            row.setFileHash(hash);
            rows.add(row);
        }
        repo.saveAll(rows);
        return rows.size();
    }

    /** Re-embeds every chunk whose vector came from a different model than the current one. */
    @Transactional
    public int reembedStale() {
        String provider = embeddings.provider();
        List<KnowledgeChunk> stale = repo.findAll().stream()
                .filter(c -> c.getEmbedding() == null || !provider.equals(c.getProvider()))
                .toList();
        if (stale.isEmpty()) {
            return 0;
        }
        log.info("Re-embedding {} chunks with {}", stale.size(), provider);
        for (int i = 0; i < stale.size(); i += 64) {
            List<KnowledgeChunk> batch = stale.subList(i, Math.min(i + 64, stale.size()));
            List<float[]> vectors = embeddings.embedAll(batch.stream().map(KnowledgeChunk::getContent).toList());
            for (int j = 0; j < batch.size(); j++) {
                batch.get(j).setEmbedding(KnowledgeChunk.encode(vectors.get(j)));
                batch.get(j).setProvider(embeddings.provider());
            }
        }
        repo.saveAll(stale);
        return stale.size();
    }

    @Transactional(readOnly = true)
    public List<DocInfo> listDocuments() {
        List<DocInfo> out = new ArrayList<>();
        for (Object[] row : repo.countBySource(KnowledgeChunk.SourceType.DOCUMENT)) {
            out.add(new DocInfo((String) row[0], ((Number) row[1]).longValue()));
        }
        return out;
    }

    @Transactional
    public void deleteDocument(String filename) {
        repo.deleteAll(repo.findBySourceTypeAndSourceName(KnowledgeChunk.SourceType.DOCUMENT, filename));
    }

    // ------------------------------------------------------------------ helpers

    private static String extractText(byte[] bytes) {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            return normalizeLines(new PDFTextStripper().getText(doc));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read this PDF (is it encrypted or corrupted?)");
        }
    }

    /**
     * Keeps the document structure that plain whitespace-flattening would lose: short title-like lines become
     * heading markers (used by the offline answerer), running headers/subtitles and the document title are dropped.
     */
    static String normalizeLines(String raw) {
        StringBuilder sb = new StringBuilder();
        boolean firstLine = true;
        for (String line : raw.split("\\R")) {
            String l = line.trim().replaceFirst("^[-\u2022*]\\s+", "");
            if (l.isEmpty() || l.equals("-") || l.contains(" | ")) {
                continue;
            }
            boolean heading = l.length() <= 60 && Character.isUpperCase(l.charAt(0)) && !l.matches(".*[.:;?!,)]$");
            if (firstLine) {
                firstLine = false;
                if (heading) {
                    continue; // the document title; the file name already carries it
                }
            }
            if (heading) {
                sb.append('\u27E6').append(l).append('\u27E7').append(' ');
            } else {
                sb.append(l).append(' ');
            }
        }
        return sb.toString();
    }

    public static String prettyName(String filename) {
        String n = filename.replaceAll("(?i)\\.pdf$", "").replace('-', ' ').replace('_', ' ').trim();
        return n.isEmpty() ? filename : n;
    }

    /** Sliding window over the text that prefers to cut at sentence ends. */
    static List<String> chunk(String text, int size, int overlap) {
        String t = text.replaceAll("\\s+", " ").trim();
        List<String> out = new ArrayList<>();
        int start = 0;
        while (start < t.length()) {
            int end = Math.min(t.length(), start + size);
            if (end < t.length()) {
                int dot = Math.max(t.lastIndexOf(". ", end), t.lastIndexOf("? ", end));
                if (dot > start + size / 2) {
                    end = dot + 1;
                }
            }
            String piece = t.substring(start, end).trim();
            if (!piece.isEmpty()) {
                out.add(piece);
            }
            if (end >= t.length()) {
                break;
            }
            int next = Math.max(end - overlap, start + 1);
            int space = t.indexOf(' ', next);
            start = (space != -1 && space < end) ? space + 1 : next;
        }
        return out;
    }
}
