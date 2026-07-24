package com.itkongxiaoyi.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * AI对话服务
 * 使用Spring AI与Ollama本地模型进行对话
 * 支持上下文记忆功能
 */
@Service
public class AiService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final StrainQueryFunction strainQueryFunction;

    @Autowired
    public AiService(OllamaChatModel ollamaChatModel, ChatMemory chatMemory, StrainQueryFunction strainQueryFunction) {
        this.chatMemory = chatMemory;
        this.strainQueryFunction = strainQueryFunction;
        this.chatClient = ChatClient.builder(ollamaChatModel)
                .defaultAdvisors(
                    new SimpleLoggerAdvisor(),
                    new MessageChatMemoryAdvisor(this.chatMemory)
                )
                .build();
    }

    /**
     * 发送消息给AI并获取回复（带上下文记忆）
     * @param userMessage 用户消息
     * @return AI的回复
     */
    public String chat(String userMessage) {
        // 始终尝试查询菌株（不限制关键词）
        String queryResult = strainQueryFunction.queryAndFormat(userMessage);
        System.out.println("Query result: " + queryResult); // 调试日志

        // 检测用户输入的语言
        boolean isEnglish = isEnglishInput(userMessage);
        
        String systemPrompt;
        if (isEnglish) {
            systemPrompt = """
                You are an AI assistant for the Halalkalibac database, specializing in helping users query strain information.
                
                You can answer various questions about strains, including:
                - Basic strain information (scientific name, number, classification, etc.)
                - Morphological characteristics of strains
                - Isolation sources of strains
                - Culture conditions of strains
                
                Please respond in English. Be friendly and professional.
                """;
        } else {
            systemPrompt = """
                你是Halalkalibac数据库的AI助手，专门帮助用户查询菌株信息。
                
                你可以回答关于菌株的各种问题，包括：
                - 菌株的基本信息（学名、编号、分类等）
                - 菌株的形态特征
                - 菌株的分离来源
                - 菌株的培养条件
                
                请用中文回答。用友好、专业的方式回答用户的问题。
                """;
        }

        String response = this.chatClient.prompt()
                .system(systemPrompt)
                .user(userMessage)
                .call()
                .content();

        // 如果有查询结果且不是"未找到"，直接附加到回复中
        if (queryResult != null && !queryResult.isEmpty() && !queryResult.contains("未找到")) {
            String resultHeader = isEnglish ? 
                "\n\n---\n📊 **Database Query Results**:\n" : 
                "\n\n---\n📊 **数据库查询结果**：\n";
            response = response + resultHeader + queryResult;
        }

        return response != null ? response : "I'm sorry, I couldn't generate a response.";
    }
    
    /**
     * 检测输入是否为英文
     */
    private boolean isEnglishInput(String message) {
        if (message == null || message.trim().isEmpty()) {
            return false;
        }
        
        // 去除空格和标点
        String cleaned = message.replaceAll("\\s+", "")
                               .replaceAll("[^a-zA-Z\\u4e00-\\u9fa5]", "");
        
        if (cleaned.isEmpty()) {
            return false;
        }
        
        // 统计英文字母和中文字符数量
        int englishCount = 0;
        int chineseCount = 0;
        
        for (char c : cleaned.toCharArray()) {
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                englishCount++;
            } else if (c >= '\u4e00' && c <= '\u9fa5') {
                chineseCount++;
            }
        }
        
        // 如果英文字母数量多于中文字符，认为是英文输入
        return englishCount > chineseCount;
    }

    /**
     * 清空对话历史
     */
    public void clearMemory() {
        // 清空默认对话的记忆
        this.chatMemory.clear("default");
    }
}
