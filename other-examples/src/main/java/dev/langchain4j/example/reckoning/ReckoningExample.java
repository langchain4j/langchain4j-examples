package dev.langchain4j.example.reckoning;

import dev.langchain4j.community.model.reckoning.ReckoningChatModel;
import dev.langchain4j.community.model.reckoning.ReckoningEmbeddingModel;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;

/** Minimal HTTP-backed Reckoning chat and embedding example. */
public final class ReckoningExample {

    private ReckoningExample() {
    }

    public static void main(String[] args) {
        String baseUrl = System.getProperty("reckoning.baseUrl", "http://localhost:8080");

        ChatModel chatModel = ReckoningChatModel.builder()
                .baseUrl(baseUrl)
                .modelName("Qwen3-0.6B-JQ4")
                .build();
        System.out.println(chatModel.chat("What is the capital of France?"));

        EmbeddingModel embeddingModel = ReckoningEmbeddingModel.builder()
                .baseUrl(baseUrl)
                .modelName("all-MiniLM-L6-v2-JQ4")
                .build();
        Embedding embedding = embeddingModel.embed("A document for semantic search").content();
        System.out.println("embedding dimensions=" + embedding.dimension());
    }
}
