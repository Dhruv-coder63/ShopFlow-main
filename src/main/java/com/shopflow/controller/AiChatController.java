
package com.shopflow.controller;

import com.shopflow.service.AiChatService;
import com.shopflow.service.SalesAnalyticsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;
    private final SalesAnalyticsService salesAnalyticsService;

    @PostMapping("/chat")
    public ChatResponse chat(
            @Valid @RequestBody ChatRequest request,
            Authentication authentication
    ) {

        String userEmail = authentication.getName();
        String conversationId = request.conversationId();

        if (!conversationId.startsWith(userEmail + ":")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid conversation ID"
            );
        }

        String message = request.message();

        // Route sales analytics queries separately.
        if (salesAnalyticsService.isAnalyticsQuery(message)) {

            boolean isAdmin = authentication.getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            authority.getAuthority()
                                    .equals("ROLE_ADMIN")
                    );

            if (!isAdmin) {
                return new ChatResponse(
                        "Sorry, sales and revenue analytics are available only to administrators."
                );
            }

            return new ChatResponse(
                    salesAnalyticsService.generateReport()
            );
        }

        // All existing customer chatbot features remain unchanged.
        String response = aiChatService.chat(
                message,
                conversationId,
                userEmail
        );

        return new ChatResponse(response);
    }

    @PostMapping("/conversations")
    public ConversationResponse createConversation(
            Authentication authentication
    ) {

        String conversationId =
                authentication.getName() + ":" + UUID.randomUUID();

        return new ConversationResponse(conversationId);
    }

    public record ChatRequest(
            @NotBlank(message = "Message cannot be empty")
            String message,

            @NotBlank(message = "Conversation ID cannot be empty")
            String conversationId
    ) {}

    public record ChatResponse(String response) {}

    public record ConversationResponse(String conversationId) {}
}
