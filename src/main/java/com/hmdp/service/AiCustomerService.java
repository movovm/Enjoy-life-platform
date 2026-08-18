package com.hmdp.service;

import com.hmdp.ai.LocalLifeAssistant;
import com.hmdp.ai.RedisChatMemoryStore;
import com.hmdp.exception.FeatureDisabledException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiCustomerService {

    private final ObjectProvider<LocalLifeAssistant> assistantProvider;
    private final RedisChatMemoryStore memoryStore;

    public String chat(Long userId, String conversationId, String message) {
        LocalLifeAssistant assistant = assistantProvider.getIfAvailable();
        if (assistant == null) {
            throw new FeatureDisabledException("AI 客服未启用，请配置 DASHSCOPE_API_KEY 并设置 AI_ENABLED=true");
        }
        return assistant.chat(memoryId(userId, conversationId), message);
    }

    public void clear(Long userId, String conversationId) {
        memoryStore.deleteMessages(memoryId(userId, conversationId));
    }

    private String memoryId(Long userId, String conversationId) {
        return userId + ":" + conversationId;
    }
}
