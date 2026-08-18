package com.hmdp.config;

import com.hmdp.ai.LocalLifeAssistant;
import com.hmdp.ai.LocalLifeTools;
import com.hmdp.ai.RedisChatMemoryStore;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class AiConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "hmdp.ai", name = "enabled", havingValue = "true")
    public OpenAiChatModel localLifeChatModel(AiProperties properties) {
        if (properties.getApiKey() == null || properties.getApiKey().trim().isEmpty()) {
            throw new IllegalStateException("AI_ENABLED=true 时必须设置 DASHSCOPE_API_KEY");
        }
        return OpenAiChatModel.builder()
                .baseUrl(properties.getBaseUrl())
                .apiKey(properties.getApiKey())
                .modelName(properties.getModelName())
                .temperature(0.2)
                .timeout(Duration.ofSeconds(30))
                .maxRetries(2)
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "hmdp.ai", name = "enabled", havingValue = "true")
    public LocalLifeAssistant localLifeAssistant(
            OpenAiChatModel chatModel,
            RedisChatMemoryStore memoryStore,
            LocalLifeTools tools) {
        return AiServices.builder(LocalLifeAssistant.class)
                .chatLanguageModel(chatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(20)
                        .chatMemoryStore(memoryStore)
                        .build())
                .tools(tools)
                .build();
    }
}

