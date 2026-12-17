
package com.shopflow.controller;

import com.shopflow.service.AiChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {

        String response = aiChatService.chat(request.message());

        return new ChatResponse(response);
    }

    public record ChatRequest(
            @NotBlank(message = "Message cannot be empty")
            String message
    ) {}

    public record ChatResponse(String response) {}
}
