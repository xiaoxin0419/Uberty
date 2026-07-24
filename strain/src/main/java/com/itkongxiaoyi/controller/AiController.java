package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AI对话控制器
 * 处理前端发送的AI对话请求
 */
@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "*")
public class AiController {

    @Autowired
    private AiService aiService;

    /**
     * 发送消息给AI并获取回复
     * @param request 包含用户消息的请求体
     * @return AI的回复
     */
    @PostMapping("/chat")
    public Map<String, String> chat(@RequestBody Map<String, String> request) {
        String userMessage = request.get("message");

        if (userMessage == null || userMessage.trim().isEmpty()) {
            return Map.of("reply", "Please enter a message.");
        }

        try {
            String reply = aiService.chat(userMessage);
            return Map.of("reply", reply);
        } catch (Exception e) {
            e.printStackTrace();
            return Map.of("reply", "Sorry, an error occurred while processing your request.");
        }
    }

    /**
     * 清空对话记忆
     * @return 操作结果
     */
    @PostMapping("/clear")
    public Map<String, String> clearMemory() {
        try {
            aiService.clearMemory();
            return Map.of("reply", "Conversation history cleared.");
        } catch (Exception e) {
            e.printStackTrace();
            return Map.of("reply", "Failed to clear conversation history.");
        }
    }
}
