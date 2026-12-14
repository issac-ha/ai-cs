package com.aics.kb.mapper;

import com.aics.kb.dto.ChunkSearchResult;
import com.aics.kb.entity.DocumentChunkEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface DocumentChunkMapper extends BaseMapper<DocumentChunkEntity> {

    @Update("UPDATE document_chunk SET embedding = CAST(#{embedding} AS vector) WHERE id = #{id}")
    int updateEmbedding(@Param("id") Long id, @Param("embedding") String embedding);

    @Select("""
            SELECT id, document_id, content,
                   1 - (embedding <=> CAST(#{embedding} AS vector)) AS score
            FROM document_chunk
            WHERE enterprise_id = #{enterpriseId}
              AND knowledge_base_id = #{knowledgeBaseId}
              AND embedding IS NOT NULL
            ORDER BY embedding <=> CAST(#{embedding} AS vector)
            LIMIT #{limit}
            """)
    List<ChunkSearchResult> searchSimilar(@Param("enterpriseId") Long enterpriseId,
                                          @Param("knowledgeBaseId") Long knowledgeBaseId,
                                          @Param("embedding") String embedding,
                                          @Param("limit") int limit);
}
