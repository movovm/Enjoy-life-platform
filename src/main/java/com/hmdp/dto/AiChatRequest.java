package com.hmdp.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class AiChatRequest {
    @NotBlank(message = "会话编号不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_-]{1,64}$", message = "会话编号格式不正确")
    private String conversationId;

    @NotBlank(message = "消息不能为空")
    @Size(max = 1000, message = "消息不能超过1000字")
    private String message;
}

