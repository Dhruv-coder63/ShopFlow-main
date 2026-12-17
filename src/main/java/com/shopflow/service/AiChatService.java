
package com.shopflow.service;

import com.shopflow.entity.Product;
import com.shopflow.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AiChatService {

    private static final Logger log =
            LoggerFactory.getLogger(AiChatService.class);

    private final ChatClient chatClient;
    private final ProductRepository productRepository;

    public AiChatService(
            ChatClient.Builder chatClientBuilder,
            ProductRepository productRepository,
            ChatMemory chatMemory
    ) {
        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();

        this.productRepository = productRepository;
    }

    // Extract budget from customer message
    private Double extractBudget(String message) {

        Pattern pattern = Pattern.compile(
                "(?:under|below|less than|within|budget of|₹|rs\\.?\\s*)(\\d+(?:,\\d+)*(?:\\.\\d+)?)",
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = pattern.matcher(message);

        if (matcher.find()) {
            String amount = matcher.group(1).replace(",", "");
            return Double.parseDouble(amount);
        }

        return null;
    }

    // Extract category from customer message
    private String extractCategory(String message) {

        String text = message.toLowerCase();

        if (text.contains("laptop") || text.contains("computer")) {
            return "Laptop";
        }

        if (text.contains("shoe") || text.contains("footwear")
                || text.contains("sneaker")) {
            return "Shoes";
        }

        if (text.contains("men") || text.contains("man's")
                || text.contains("mens")) {
            return "Men";
        }

        if (text.contains("women") || text.contains("woman")
                || text.contains("ladies")) {
            return "Women";
        }

        if (text.contains("accessory") || text.contains("accessories")) {
            return "Accessories";
        }

        return null;
    }

    public String chat(String message, String conversationId) {
        try {

            // Extract customer budget
            Double budget = extractBudget(message);

            // Extract customer category
            String category = extractCategory(message);

            // Fetch and filter products from MongoDB
            List<Product> products = productRepository.findAll()
                    .stream()
                    .filter(product -> product.getQuantity() != null)
                    .filter(product -> product.getQuantity() > 0)
                    .filter(product -> product.getPrice() != null)
                    .filter(product -> budget == null ||
                            product.getPrice() <= budget)
                    .filter(product -> category == null ||
                            (product.getCategory() != null &&
                                    product.getCategory().equalsIgnoreCase(category)))
                    .toList();

            // Prepare actual product information
            String productContext = products.stream()
                    .map(product -> String.format(
                            """
                            Name: %s
                            Description: %s
                            Category: %s
                            Price: ₹%s
                            Available Quantity: %s
                            """,
                            product.getName(),
                            product.getDescription(),
                            product.getCategory(),
                            product.getPrice(),
                            product.getQuantity()
                    ))
                    .reduce((a, b) -> a + "\n" + b)
                    .orElse("No matching in-stock products are currently available.");

            return chatClient.prompt()
                    .advisors(a -> a.param(
                            ChatMemory.CONVERSATION_ID,
                            conversationId
                    ))
                    .system("""
                            You are ShopFlow AI Shopping Assistant.

                            Help customers choose products.
                            Be friendly, professional and concise.

                            CONVERSATION MEMORY:
                            - Remember previous messages in this conversation.
                            - Understand follow-up questions using conversation history.
                            - If customer says "cheaper one", "that product",
                              or "is it in stock?", use previous conversation context.

                            PRODUCT RULES:
                            - Recommend products only from the provided inventory.
                            - Always use actual product names and prices.
                            - Never invent products, prices or stock quantities.
                            - Recommend only products with quantity greater than 0.
                            - Never recommend out-of-stock products.

                            SMART BUDGET RECOMMENDATIONS:
                            - Recommend only products within the customer's budget.
                            - Never recommend products above the budget.
                            - If no product fits, clearly inform the customer.

                            CATEGORY RULES:
                            - Recommend only products matching the requested category.
                            - If no matching product exists, clearly inform the customer.
                            - Never invent a category or product.

                            ShopFlow live filtered product inventory:
                            """ + productContext)
                    .user(message)
                    .call()
                    .content();

        } catch (Exception e) {
            log.error("Gemini API error while generating response:", e);
            throw new RuntimeException("Failed to generate content", e);
        }
    }
}
