package com.shopflow.service;

import com.shopflow.entity.Product;
import com.shopflow.repository.ProductRepository;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ProductRecommendationService {
    private static final Logger log = LoggerFactory.getLogger(ProductRecommendationService.class);
    private static final Pattern OBJECT_ID = Pattern.compile("[a-fA-F0-9]{24}");

    private final ChatClient chatClient;
    private final ProductRepository productRepository;

    public ProductRecommendationService(ChatClient.Builder builder, ProductRepository productRepository) {
        this.chatClient = builder.build();
        this.productRepository = productRepository;
    }

    public List<Product> recommend(String productId) {
        Product selected = productRepository.findById(new ObjectId(productId)).orElse(null);
        if (selected == null) return List.of();

        List<Product> candidates = productRepository.findAll().stream()
                .filter(product -> product.getId() != null
                        && !product.getId().equals(selected.getId())
                        && product.getQuantity() != null && product.getQuantity() > 0)
                .toList();
        if (candidates.isEmpty()) return List.of();

        try {
            String catalog = candidates.stream()
                    .map(product -> String.format("id=%s | name=%s | category=%s | brand=%s | description=%s | price=%s",
                            product.getId().toHexString(), product.getName(), product.getCategory(),
                            product.getBrand(), product.getDescription(), product.getPrice()))
                    .reduce((left, right) -> left + "\n" + right).orElse("");
            String answer = chatClient.prompt()
                    .system("""
                            You are an ecommerce product recommender. Pick up to four in-stock products from the supplied catalog that best complement or relate to the selected item. You may recommend complementary categories (for example, clothing with a matching accessory). Return only the exact catalog product IDs, one per line, with no other text. Never invent IDs.
                            """)
                    .user("Selected product: " + selected.getName() + " | " + selected.getCategory()
                            + " | " + selected.getDescription() + "\nCatalog:\n" + catalog)
                    .call().content();

            Set<String> allowedIds = candidates.stream().map(p -> p.getId().toHexString()).collect(java.util.stream.Collectors.toSet());
            Matcher matcher = OBJECT_ID.matcher(answer == null ? "" : answer);
            java.util.LinkedHashSet<String> recommendedIds = new java.util.LinkedHashSet<>();
            while (matcher.find() && recommendedIds.size() < 4) {
                String id = matcher.group();
                if (allowedIds.contains(id)) recommendedIds.add(id);
            }
            if (!recommendedIds.isEmpty()) {
                return candidates.stream().filter(p -> recommendedIds.contains(p.getId().toHexString()))
                        .sorted((a, b) -> Integer.compare(
                                new java.util.ArrayList<>(recommendedIds).indexOf(a.getId().toHexString()),
                                new java.util.ArrayList<>(recommendedIds).indexOf(b.getId().toHexString())))
                        .toList();
            }
        } catch (Exception exception) {
            log.warn("AI product recommendations unavailable for {}; using catalog matching", productId, exception);
        }

        return candidates.stream()
                .sorted((a, b) -> Integer.compare(score(b, selected), score(a, selected)))
                .limit(4)
                .toList();
    }

    private int score(Product candidate, Product selected) {
        int score = 0;
        if (candidate.getCategory() != null && candidate.getCategory().equalsIgnoreCase(selected.getCategory())) score += 5;
        if (candidate.getBrand() != null && candidate.getBrand().equalsIgnoreCase(selected.getBrand())) score += 3;
        if (candidate.getPrice() != null && selected.getPrice() != null
                && candidate.getPrice() > 0 && selected.getPrice() > 0) {
            double priceRatio = Math.min(candidate.getPrice(), selected.getPrice())
                    / Math.max(candidate.getPrice(), selected.getPrice());
            if (priceRatio >= 0.7) score += 2;
            else if (priceRatio >= 0.4) score++;
        }
        String source = (selected.getName() + " " + selected.getDescription()).toLowerCase();
        String target = (candidate.getName() + " " + candidate.getDescription()).toLowerCase();
        for (String word : source.split("\\W+")) {
            if (word.length() > 3 && target.contains(word)) score++;
        }
        return score;
    }
}
