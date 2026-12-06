package com.example.rag.config;

import java.io.IOException;
import com.example.rag.service.NoticeLoader;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
public class RagConfig {
    @Bean
    @Lazy
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel, NoticeLoader loader) throws IOException {
        var store = SimpleVectorStore.builder(embeddingModel).build();
        store.add(loader.load());
        return store;
    }
}
