package com.shopsphere.ai;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {

    List<KnowledgeChunk> findBySourceType(KnowledgeChunk.SourceType type);

    List<KnowledgeChunk> findBySourceTypeAndSourceName(KnowledgeChunk.SourceType type, String sourceName);

    /** Rows of [sourceName, chunkCount]. */
    @Query("select c.sourceName, count(c) from KnowledgeChunk c where c.sourceType = :type group by c.sourceName order by c.sourceName")
    List<Object[]> countBySource(@Param("type") KnowledgeChunk.SourceType type);
}
