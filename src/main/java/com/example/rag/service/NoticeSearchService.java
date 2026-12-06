package com.example.rag.service;

import java.util.List;
import com.example.rag.model.Source;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NoticeSearchService {
    private final ObjectProvider<SimpleVectorStore> store;
    private final int topK;
    private final double threshold;

    public NoticeSearchService(ObjectProvider<SimpleVectorStore> store,
            @Value("${app.rag.top-k}") int topK,
            @Value("${app.rag.similarity-threshold}") double threshold) {
        this.store = store;
        this.topK = topK;
        this.threshold = threshold;
    }

    public List<Source> search(String query) {
        List<Document> found;
        try {
            found = store.getObject().similaritySearch(SearchRequest.builder()
                    .query(query).topK(topK).similarityThreshold(threshold).build());
        } catch (RuntimeException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "안내문 검색에 실패했습니다. Ollama와 임베딩 모델을 확인해 주세요.", error);
        }
        return found.stream().map(document -> new Source(
                document.getMetadata().get("title").toString(),
                document.getMetadata().get("chunkId").toString(),
                document.getText(), document.getScore())).toList();
    }
}
