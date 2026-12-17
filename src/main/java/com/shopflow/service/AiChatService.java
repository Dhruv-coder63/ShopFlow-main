
package com.shopflow.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiChatService {

    private final ChatClient chatClient;

    public AiChatService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public String chat(String message) {

        return chatClient.prompt()
                .system("""
                        You are ShopFlow AI Shopping Assistant.
                        Help customers with shopping-related questions.
                        Be friendly, professional and concise.
                        Do not invent product names, prices or stock availability.
                        """)
                .user(message)
                .call()
                .content();
    }
}
