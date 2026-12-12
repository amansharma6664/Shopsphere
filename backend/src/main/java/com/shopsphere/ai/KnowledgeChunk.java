package com.shopsphere.ai;

import jakarta.persistence.*;
import java.nio.ByteBuffer;
import java.time.Instant;

/**
 * One searchable piece of knowledge (a slice of a PDF, or one product) together with its
 * embedding vector. The vectors live in MySQL, so no separate vector database has to be installed.
 */
@Entity
@Table(name = "knowledge_chunks")
public class KnowledgeChunk {

    public enum SourceType { DOCUMENT, PRODUCT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SourceType sourceType;

    /** PDF file name, or "product:<id>". */
    @Column(nullable = false)
    private String sourceName;

    /** Product id for PRODUCT chunks. */
    private Long refId;

    private int chunkIndex;

    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String content;

    @Column(columnDefinition = "LONGBLOB")
    private byte[] embedding;

    /** Which embedding model produced the vector, e.g. "openai:text-embedding-3-small". */
    @Column(length = 100)
    private String provider;

    /** SHA-256 of the source file (documents) or of the product text (products). */
    @Column(length = 64)
    private String fileHash;

    private Instant createdAt = Instant.now();

    public static byte[] encode(float[] vector) {
        ByteBuffer buf = ByteBuffer.allocate(vector.length * 4);
        for (float f : vector) {
            buf.putFloat(f);
        }
        return buf.array();
    }

    public static float[] decode(byte[] bytes) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        float[] v = new float[bytes.length / 4];
        for (int i = 0; i < v.length; i++) {
            v[i] = buf.getFloat();
        }
        return v;
    }

    public Long getId() { return id; }
    public SourceType getSourceType() { return sourceType; }
    public void setSourceType(SourceType sourceType) { this.sourceType = sourceType; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }
    public int getChunkIndex() { return chunkIndex; }
    public void setChunkIndex(int chunkIndex) { this.chunkIndex = chunkIndex; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public byte[] getEmbedding() { return embedding; }
    public void setEmbedding(byte[] embedding) { this.embedding = embedding; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    public Instant getCreatedAt() { return createdAt; }
}
