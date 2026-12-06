package com.example.rag.repository;

import com.example.rag.model.Question;
import com.example.rag.model.Source;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface QuestionMapper {
    @Insert("INSERT INTO aics_inquiries (content, answer) VALUES (#{content}, #{answer})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Question question);

    @Insert("""
            INSERT INTO aics_inquiry_sources (inquiry_id, source_order, title, chunk_id, source_text, score)
            VALUES (#{inquiryId}, #{order}, #{source.title}, #{source.chunkId}, #{source.text}, #{source.score})
            """)
    int insertSource(@Param("inquiryId") long inquiryId, @Param("order") int order,
            @Param("source") Source source);
}
