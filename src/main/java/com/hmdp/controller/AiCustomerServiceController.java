package com.hmdp.controller;

import com.hmdp.audit.AuditLog;
import com.hmdp.dto.AiChatRequest;
import com.hmdp.dto.Result;
import com.hmdp.limiter.annotation.RateLimiter;
import com.hmdp.service.AiCustomerService;
import com.hmdp.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Pattern;

@Validated
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiCustomerServiceController {

    private final AiCustomerService aiCustomerService;

    @PostMapping("/chat")
    @AuditLog("ai.chat")
    @RateLimiter(key = "ai:chat:", window = 60, limit = 20, type = RateLimiter.LimitType.USER,
            message = "AI 咨询过于频繁，请稍后再试")
    public Result chat(@Valid @RequestBody AiChatRequest request) {
        String answer = aiCustomerService.chat(
                UserHolder.getUser().getId(), request.getConversationId(), request.getMessage());
        return Result.ok(answer);
    }

    @DeleteMapping("/conversations/{conversationId}")
    public Result clearConversation(
            @PathVariable
            @Pattern(regexp = "^[A-Za-z0-9_-]{1,64}$", message = "会话编号格式不正确")
            String conversationId) {
        aiCustomerService.clear(UserHolder.getUser().getId(), conversationId);
        return Result.ok();
    }
}

