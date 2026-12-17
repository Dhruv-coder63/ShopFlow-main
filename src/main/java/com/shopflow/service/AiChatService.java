
package com.shopflow.service;

import com.shopflow.entity.Product;
import com.shopflow.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AiChatService {

    private static final Logger log =
            LoggerFactory.getLogger(AiChatService.class);

    private final ChatClient chatClient;
    private final ProductRepository productRepository;
    private final UserPreferenceService userPreferenceService;

    public AiChatService(
            ChatClient.Builder chatClientBuilder,
            ProductRepository productRepository,
            ChatMemory chatMemory,
            UserPreferenceService userPreferenceService
    ) {
        this.userPreferenceService = userPreferenceService;
        this.productRepository = productRepository;

        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();
    }

    // Extract prices from message.
    private List<Double> extractPrices(String message) {
        List<Double> prices = new ArrayList<>();

        Matcher matcher = Pattern.compile(
                "\\d+(?:,\\d{3})*(?:\\.\\d+)?"
        ).matcher(message);

        while (matcher.find()) {
            prices.add(Double.parseDouble(
                    matcher.group().replace(",", "")
            ));
        }

        return prices;
    }

    // Extract maximum budget.
    private Double extractBudget(String message) {
        String text = message.toLowerCase();

        if (isStockQuery(text)) {
            return null;
        }

        List<Double> prices = extractPrices(message);

        if (prices.isEmpty()) {
            return null;
        }

        if (text.contains("under")
                || text.contains("below")
                || text.contains("less than")
                || text.contains("within")
                || text.contains("budget")) {
            return prices.get(0);
        }

        return null;
    }

    // Detect stock-related queries.
    private boolean isStockQuery(String text) {
        return text.contains("stock")
                || text.contains("inventory")
                || text.contains("out of stock")
                || text.contains("almost out")
                || text.contains("running out")
                || text.contains("limited stock");
    }

    // Extract product category.
    private String extractCategory(String message) {
        String text = message.toLowerCase();

        if (text.matches(".*\\b(laptop|laptops|computer|computers)\\b.*")) {
            return "Laptop";
        }

        if (text.matches(".*\\b(shoe|shoes|footwear|sneaker|sneakers)\\b.*")) {
            return "Shoes";
        }

        if (text.matches(".*\\b(women|woman|ladies)\\b.*")) {
            return "Women";
        }

        if (text.matches(".*\\b(men|man's|mens)\\b.*")) {
            return "Men";
        }

        if (text.matches(".*\\b(accessory|accessories)\\b.*")) {
            return "Accessories";
        }

        return null;
    }

    // Extract favourite brand declaration.
    private String extractFavouriteBrand(String message) {
        Pattern pattern = Pattern.compile(
                "(?i)^\\s*my\\s+favou?rite\\s+brand\\s+is\\s+([a-zA-Z0-9&.-]+)[.!?]*\\s*$|"
                        + "^\\s*([a-zA-Z0-9&.-]+)\\s+is\\s+my\\s+favou?rite\\s+brand[.!?]*\\s*$"
        );

        Matcher matcher = pattern.matcher(message);

        if (matcher.matches()) {
            String brand = matcher.group(1) != null
                    ? matcher.group(1)
                    : matcher.group(2);

            return brand.replaceAll("[.,!?]+$", "");
        }

        return null;
    }

    // Extract favourite category declaration.
    private String extractFavouriteCategory(String message) {
        Pattern pattern = Pattern.compile(
                "(?i)\\bmy\\s+favou?rite\\s+category\\s+is\\s+"
                        + "(laptop|shoes|men|women|accessories)\\b"
        );

        Matcher matcher = pattern.matcher(message);

        if (matcher.find()) {
            return switch (matcher.group(1).toLowerCase()) {
                case "laptop" -> "Laptop";
                case "shoes" -> "Shoes";
                case "men" -> "Men";
                case "women" -> "Women";
                case "accessories" -> "Accessories";
                default -> null;
            };
        }

        return null;
    }

    // Recommendation detection.
    private boolean wantsRecommendations(String message) {
        String text = message.toLowerCase();

        return text.matches(
                ".*\\b(recommend|recommendations|suggest|suggestions|products|items|collection|shopping)\\b.*"
        ) || text.contains("show me")
                || text.contains("find something")
                || text.contains("what can i buy");
    }

    // Comparison detection.
    private boolean wantsProductComparison(String message) {
        String text = message.toLowerCase();

        return text.contains("compare")
                || text.contains("comparison")
                || text.contains("difference between")
                || text.contains("which is better")
                || text.contains("versus")
                || text.contains(" vs ");
    }

    // Low stock detection.
    private boolean wantsLowStockProducts(String message) {
        String text = message.toLowerCase();

        return text.contains("low stock")
                || text.contains("almost out of stock")
                || text.contains("running out of stock")
                || text.contains("limited stock")
                || text.contains("stock below")
                || text.contains("stock under")
                || text.contains("stock less than")
                || text.contains("stock of")
                || text.contains("stock at")
                || text.contains("stock <= ")
                || text.contains("stock < ");
    }

    // Extract stock limit. Default is 5.
    private int extractStockLimit(String message) {
        Matcher matcher = Pattern.compile(
                "(?i)stock\\s*(?:of|at|below|under|less than|<=|<)?\\s*(\\d+)"
        ).matcher(message);

        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        return 5;
    }

    // Check whether stock limit is exclusive.
    private boolean isExclusiveStockLimit(String message) {
        String text = message.toLowerCase();

        return text.contains("stock below")
                || text.contains("stock under")
                || text.contains("stock less than")
                || text.contains("stock < ");
    }

    // Price range detection.
    private boolean wantsPriceRangeSearch(String message) {
        String text = message.toLowerCase();

        if (isStockQuery(text)) {
            return false;
        }

        boolean hasPrice = !extractPrices(message).isEmpty();

        boolean hasPriceKeyword =
                text.contains("under")
                        || text.contains("below")
                        || text.contains("less than")
                        || text.contains("above")
                        || text.contains("over")
                        || text.contains("between")
                        || text.contains("price range")
                        || text.contains("price");

        return hasPrice && hasPriceKeyword;
    }

    // Availability detection.
    private boolean wantsAvailabilityCheck(String message) {
        String text = message.toLowerCase();

        // Stock threshold queries belong to low-stock search.
        if (wantsLowStockProducts(message)
                || isStockQuery(text)) {
            return false;
        }

        return text.contains("available")
                || text.contains("in stock")
                || text.contains("out of stock")
                || text.contains("availability")
                || text.contains("stock status")
                || text.contains("how many");
    }

    // Cheapest products detection.
    private boolean wantsCheapestProducts(String message) {
        String text = message.toLowerCase();

        return text.contains("cheapest")
                || text.contains("lowest price")
                || text.contains("cheaper products")
                || text.contains("least expensive");
    }

    // Most expensive products detection.
    private boolean wantsMostExpensiveProducts(String message) {
        String text = message.toLowerCase();

        return text.contains("most expensive")
                || text.contains("highest price")
                || text.contains("costliest")
                || text.contains("expensive products");
    }

    // Similar products detection.
    private boolean wantsSimilarProducts(String message) {
        String text = message.toLowerCase();

        return text.contains("similar to")
                || text.contains("similar products")
                || text.contains("similar shoes")
                || text.contains("alternatives to")
                || text.contains("like this product");
    }

    // Extract requested brand from inventory.
    private String extractRequestedBrand(String message) {
        String text = message.toLowerCase();

        return productRepository.findAll().stream()
                .map(Product::getBrand)
                .filter(brand -> brand != null && !brand.isBlank())
                .filter(brand -> text.contains(brand.toLowerCase()))
                .findFirst()
                .orElse(null);
    }

    // Brand/category search detection.
    private boolean wantsBrandCategorySearch(String message) {
        return extractCategory(message) != null
                || extractRequestedBrand(message) != null;
    }

    // Common product formatting.
    private String formatProducts(List<Product> products) {
        return products.stream()
                .map(product -> String.format(
                        "Product: %s | Brand: %s | Category: %s | Price: ₹%s | Stock: %s",
                        product.getName(),
                        product.getBrand() != null
                                ? product.getBrand() : "Not specified",
                        product.getCategory(),
                        product.getPrice(),
                        product.getQuantity()
                ))
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No matching products found.");
    }

    public String chat(
            String message,
            String conversationId,
            String userEmail
    ) {
        try {
            // Save favourite brand.
            String favouriteBrand = null;

            if (message != null && !message.trim().endsWith("?")) {
                favouriteBrand = extractFavouriteBrand(message);
            }

            if (favouriteBrand != null && !favouriteBrand.isBlank()) {
                userPreferenceService.saveFavouriteBrand(
                        userEmail,
                        favouriteBrand
                );
            }

            // Retrieve favourite brand.
            String savedFavouriteBrand = userPreferenceService
                    .getFavouriteBrand(userEmail)
                    .orElse("Not provided yet");

            // Save favourite category.
            String favouriteCategory = extractFavouriteCategory(message);

            if (favouriteCategory != null) {
                userPreferenceService.saveFavouriteCategory(
                        userEmail,
                        favouriteCategory
                );
            }

            // Retrieve favourite category.
            String savedFavouriteCategory = userPreferenceService
                    .getFavouriteCategory(userEmail)
                    .orElse("Not provided yet");

            // Extract filters.
            Double budget = extractBudget(message);
            String category = extractCategory(message);

            boolean recommendationRequest = wantsRecommendations(message);

            boolean hasSavedBrand =
                    !savedFavouriteBrand.equalsIgnoreCase("Not provided yet")
                            && !savedFavouriteBrand.isBlank();

            boolean hasSavedCategory =
                    !savedFavouriteCategory.equalsIgnoreCase("Not provided yet")
                            && !savedFavouriteCategory.isBlank();

            boolean explicitCategory = category != null;

            boolean personalizedBrandRecommendation =
                    recommendationRequest && hasSavedBrand;

            boolean personalizedCategoryRecommendation =
                    recommendationRequest
                            && !explicitCategory
                            && !hasSavedBrand
                            && hasSavedCategory;

            if (personalizedCategoryRecommendation) {
                category = savedFavouriteCategory;
            }

            final String selectedCategory = category;

            final String selectedBrand =
                    personalizedBrandRecommendation
                            ? savedFavouriteBrand
                            : null;

            // Available products: in-stock only.
            List<Product> availableProducts = productRepository.findAll()
                    .stream()
                    .filter(product -> product.getQuantity() != null)
                    .filter(product -> product.getQuantity() > 0)
                    .filter(product -> product.getPrice() != null)
                    .filter(product -> budget == null
                            || product.getPrice() <= budget)
                    .toList();

            // 1. LOW STOCK SEARCH
            // Execute before availability and price searches.
            if (wantsLowStockProducts(message)
                    && !wantsProductComparison(message)) {

                int stockLimit = extractStockLimit(message);
                boolean exclusive = isExclusiveStockLimit(message);

                List<Product> lowStockProducts = productRepository.findAll()
                        .stream()
                        .filter(product -> product.getQuantity() != null)
                        .filter(product -> product.getQuantity() > 0)
                        .filter(product -> exclusive
                                ? product.getQuantity() < stockLimit
                                : product.getQuantity() <= stockLimit)
                        .filter(product -> product.getPrice() != null)
                        .sorted(Comparator.comparing(Product::getQuantity))
                        .toList();

                if (lowStockProducts.isEmpty()) {
                    return "No low stock products currently available.";
                }

                String response = formatProducts(lowStockProducts);

                return chatClient.prompt()
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .system("""
                                You are ShopFlow AI Inventory Assistant.

                                Low stock products from live inventory:
                                %s

                                Rules:
                                - Show every supplied product separately.
                                - Preserve the supplied order.
                                - Never invent product information.
                                - Clearly show stock quantity.
                                - Do not add products that are not supplied.
                                """.formatted(response))
                        .user(message)
                        .call()
                        .content();
            }

            // 2. PRODUCT AVAILABILITY CHECKER
            if (wantsAvailabilityCheck(message)
                    && !wantsProductComparison(message)) {

                String searchText = message.toLowerCase();

                List<Product> matchedProducts = productRepository.findAll()
                        .stream()
                        .filter(product -> {
                            String name = product.getName() == null
                                    ? "" : product.getName().toLowerCase();

                            String brand = product.getBrand() == null
                                    ? "" : product.getBrand().toLowerCase();

                            return (!name.isBlank()
                                    && searchText.contains(name))
                                    || (!brand.isBlank()
                                    && searchText.contains(brand));
                        })
                        .toList();

                if (matchedProducts.isEmpty()) {
                    return "No matching products found in our inventory.";
                }

                StringBuilder response = new StringBuilder(
                        "Here is the live product availability:\n\n"
                );

                for (int i = 0; i < matchedProducts.size(); i++) {
                    Product product = matchedProducts.get(i);
                    Integer stock = product.getQuantity();

                    String status = stock == null
                            ? "UNKNOWN"
                            : stock > 0 ? "IN STOCK" : "OUT OF STOCK";

                    response.append("Product Record ")
                            .append(i + 1)
                            .append("\nProduct Name: ")
                            .append(product.getName())
                            .append("\nBrand: ")
                            .append(product.getBrand() != null
                                    ? product.getBrand() : "Not specified")
                            .append("\nCategory: ")
                            .append(product.getCategory())
                            .append("\nPrice: ₹")
                            .append(product.getPrice())
                            .append("\nStock Quantity: ")
                            .append(stock != null ? stock : "Unknown")
                            .append("\nStatus: ")
                            .append(status)
                            .append("\n\n");
                }

                return response.toString();
            }

            // 3. PRICE RANGE SEARCH
            if (wantsPriceRangeSearch(message)
                    && !wantsProductComparison(message)) {

                String text = message.toLowerCase();
                List<Double> prices = extractPrices(message);

                if (prices.isEmpty()) {
                    return "Please mention a price. Example: Show Nike shoes under 1000.";
                }

                String requestedCategory = extractCategory(message);
                String requestedBrand = extractRequestedBrand(message);

                List<Product> matchingProducts = availableProducts.stream()
                        .filter(product -> requestedCategory == null
                                || (product.getCategory() != null
                                && product.getCategory().equalsIgnoreCase(
                                requestedCategory)))
                        .filter(product -> requestedBrand == null
                                || (product.getBrand() != null
                                && product.getBrand().equalsIgnoreCase(
                                requestedBrand)))
                        .filter(product -> {
                            double price = product.getPrice();

                            if (text.contains("between")) {
                                if (prices.size() < 2) {
                                    return false;
                                }

                                double minimum = Math.min(
                                        prices.get(0), prices.get(1)
                                );

                                double maximum = Math.max(
                                        prices.get(0), prices.get(1)
                                );

                                return price >= minimum && price <= maximum;
                            }

                            if (text.contains("under")
                                    || text.contains("below")
                                    || text.contains("less than")) {
                                return price < prices.get(0);
                            }

                            if (text.contains("above")
                                    || text.contains("over")) {
                                return price > prices.get(0);
                            }

                            if (text.contains("price range")
                                    && prices.size() >= 2) {
                                double minimum = Math.min(
                                        prices.get(0), prices.get(1)
                                );

                                double maximum = Math.max(
                                        prices.get(0), prices.get(1)
                                );

                                return price >= minimum && price <= maximum;
                            }

                            return false;
                        })
                        .sorted(Comparator.comparing(Product::getPrice))
                        .toList();

                if (matchingProducts.isEmpty()) {
                    return "No products found matching your brand, category and price requirements.";
                }

                return "Here are the matching products:\n\n"
                        + formatProducts(matchingProducts);
            }

            // 4. BRAND + CATEGORY SEARCH
            if (wantsBrandCategorySearch(message)
                    && !wantsProductComparison(message)) {

                String requestedCategory = extractCategory(message);
                String requestedBrand = extractRequestedBrand(message);

                List<Product> matchingProducts = availableProducts.stream()
                        .filter(product -> requestedCategory == null
                                || (product.getCategory() != null
                                && product.getCategory().equalsIgnoreCase(
                                requestedCategory)))
                        .filter(product -> requestedBrand == null
                                || (product.getBrand() != null
                                && product.getBrand().equalsIgnoreCase(
                                requestedBrand)))
                        .toList();

                String searchContext = formatProducts(matchingProducts);

                return chatClient.prompt()
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .system("""
                                You are ShopFlow AI Product Search Assistant.

                                Matching products from live inventory:
                                %s

                                Rules:
                                - Treat every inventory record as a separate product.
                                - Always list all matching records separately.
                                - Never merge products with identical names.
                                - Show only supplied matching products.
                                - Never invent product information.
                                - Show product name, brand, category, price and stock.
                                """.formatted(searchContext))
                        .user(message)
                        .call()
                        .content();
            }

            // 5. SIMILAR PRODUCT SEARCH
            if (wantsSimilarProducts(message)) {

                String searchText = message.toLowerCase();

                Product referenceProduct = availableProducts.stream()
                        .filter(product -> product.getName() != null
                                && searchText.contains(
                                product.getName().toLowerCase()))
                        .findFirst()
                        .orElse(null);

                List<Product> similarProducts = referenceProduct == null
                        ? List.of()
                        : availableProducts.stream()
                        .filter(product -> product.getCategory() != null
                                && referenceProduct.getCategory() != null
                                && product.getCategory().equalsIgnoreCase(
                                referenceProduct.getCategory()))
                        .filter(product -> !product.getId().equals(
                                referenceProduct.getId()))
                        .toList();

                String similarContext = formatProducts(similarProducts);

                String referenceContext = referenceProduct == null
                        ? "Reference product not found."
                        : String.format(
                        "Name: %s | Brand: %s | Category: %s | Price: ₹%s",
                        referenceProduct.getName(),
                        referenceProduct.getBrand(),
                        referenceProduct.getCategory(),
                        referenceProduct.getPrice()
                );

                return chatClient.prompt()
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .system("""
                                You are ShopFlow AI Similar Product Assistant.

                                Reference product:
                                %s

                                Similar products:
                                %s

                                Rules:
                                - Recommend only supplied similar products.
                                - Products must belong to the same category.
                                - Never recommend the reference product itself.
                                - Never invent product details.
                                - If no similar products are found, clearly say so.
                                """.formatted(referenceContext, similarContext))
                        .user(message)
                        .call()
                        .content();
            }

            // 6. MOST EXPENSIVE PRODUCTS
            if (wantsMostExpensiveProducts(message)) {

                List<Product> expensiveProducts = availableProducts.stream()
                        .sorted(Comparator.comparing(
                                Product::getPrice).reversed())
                        .limit(5)
                        .toList();

                String context = formatProducts(expensiveProducts);

                return chatClient.prompt()
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .system("""
                                You are ShopFlow AI Shopping Assistant.

                                Available products:
                                %s

                                Rules:
                                - Products are sorted from highest to lowest price.
                                - Preserve supplied order.
                                - Show all supplied records separately.
                                - Never invent product information.
                                """.formatted(context))
                        .user(message)
                        .call()
                        .content();
            }

            // 7. CHEAPEST PRODUCTS
            if (wantsCheapestProducts(message)) {

                List<Product> cheapestProducts = availableProducts.stream()
                        .sorted(Comparator.comparing(Product::getPrice))
                        .limit(5)
                        .toList();

                String context = formatProducts(cheapestProducts);

                return chatClient.prompt()
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .system("""
                                You are ShopFlow AI Shopping Assistant.

                                Available products:
                                %s

                                Rules:
                                - Products are sorted from lowest to highest price.
                                - Preserve supplied order.
                                - Show all supplied records separately.
                                - Never invent product information.
                                """.formatted(context))
                        .user(message)
                        .call()
                        .content();
            }

            // 8. PRODUCT COMPARISON
            if (wantsProductComparison(message)) {

                String customerMessage = message.toLowerCase();

                List<Product> requestedProducts = availableProducts.stream()
                        .filter(product -> {
                            String productName = product.getName() == null
                                    ? "" : product.getName().toLowerCase().trim();

                            String productBrand = product.getBrand() == null
                                    ? "" : product.getBrand().toLowerCase().trim();

                            boolean nameMentioned = !productName.isBlank()
                                    && customerMessage.contains(productName);

                            boolean brandMentioned = !productBrand.isBlank()
                                    && customerMessage.contains(productBrand);

                            return nameMentioned
                                    && (productBrand.isBlank() || brandMentioned);
                        })
                        .toList();

                String comparisonContext = requestedProducts.stream()
                        .map(product -> String.format(
                                """
                                Product: %s
                                Brand: %s
                                Category: %s
                                Price: ₹%s
                                Description: %s
                                Available Stock: %s
                                """,
                                product.getName(),
                                product.getBrand() != null
                                        ? product.getBrand() : "Not specified",
                                product.getCategory(),
                                product.getPrice(),
                                product.getDescription(),
                                product.getQuantity()
                        ))
                        .reduce((a, b) -> a + "\n" + b)
                        .orElse("No exact requested products found in inventory.");

                String alternativesContext = formatProducts(
                        availableProducts.stream()
                                .filter(product -> !requestedProducts.contains(product))
                                .toList()
                );

                return chatClient.prompt()
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .system("""
                                You are ShopFlow AI Product Comparison Assistant.

                                STRICT RULES:
                                - Compare only exact requested products.
                                - Never replace missing products with alternatives.
                                - Never include alternatives in the comparison table.
                                - Clearly identify unavailable requested products.
                                - Never invent product details.
                                - If categories differ, explain that clearly.
                                - Show alternatives under a separate heading.

                                REQUESTED PRODUCTS:
                                %s

                                ALTERNATIVES:
                                %s
                                """.formatted(
                                comparisonContext,
                                alternativesContext
                        ))
                        .user(message)
                        .call()
                        .content();
            }

            // 9. PERSONALIZED PRODUCT RECOMMENDATIONS
            List<Product> categoryProducts = availableProducts.stream()
                    .filter(product -> selectedCategory == null
                            || (product.getCategory() != null
                            && product.getCategory().equalsIgnoreCase(
                            selectedCategory)))
                    .toList();

            List<Product> brandProducts = selectedBrand == null
                    ? categoryProducts
                    : categoryProducts.stream()
                    .filter(product -> product.getBrand() != null
                            && product.getBrand().equalsIgnoreCase(
                            selectedBrand))
                    .toList();

            List<Product> products;
            String recommendationContext;

            if (selectedBrand != null && !brandProducts.isEmpty()) {
                products = brandProducts;

                recommendationContext =
                        "Recommend products matching the saved favourite brand: "
                                + savedFavouriteBrand;

            } else if (selectedBrand != null
                    && !explicitCategory
                    && hasSavedCategory) {

                products = availableProducts.stream()
                        .filter(product -> product.getCategory() != null
                                && product.getCategory().equalsIgnoreCase(
                                savedFavouriteCategory))
                        .toList();

                recommendationContext =
                        "No in-stock products found for favourite brand "
                                + savedFavouriteBrand
                                + ". Use saved favourite category "
                                + savedFavouriteCategory
                                + " as fallback and explain this.";

            } else {
                products = brandProducts;

                recommendationContext = selectedBrand != null
                        ? "No matching in-stock products found for favourite brand "
                        + savedFavouriteBrand
                        : personalizedCategoryRecommendation
                        ? "Recommendations based on saved favourite category: "
                        + savedFavouriteCategory
                        : "Use the explicitly requested category if provided.";
            }

            String productContext = products.stream()
                    .map(product -> String.format(
                            """
                            Name: %s
                            Brand: %s
                            Description: %s
                            Category: %s
                            Price: ₹%s
                            Available Quantity: %s
                            """,
                            product.getName(),
                            product.getBrand() != null
                                    ? product.getBrand() : "Not specified",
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
                            - Remember previous messages.
                            - Understand follow-up questions using conversation history.

                            CUSTOMER PREFERENCES:
                            - Favourite brand: %s
                            - Favourite category: %s
                            - Never guess customer preferences.

                            PERSONALIZED RECOMMENDATIONS:
                            - %s
                            - Recommend only products from supplied inventory.
                            - Explain fallback recommendations when applicable.

                            PRODUCT RULES:
                            - Never invent products, brands, prices or stock.
                            - Recommend only products with quantity greater than zero.
                            - Never recommend out-of-stock products.

                            BUDGET RULES:
                            - Recommend only products within the customer's budget.
                            - Never recommend products above the budget.

                            CATEGORY RULES:
                            - Recommend only products matching the requested category.
                            - If no matching products exist, inform the customer.

                            LIVE FILTERED INVENTORY:
                            %s
                            """.formatted(
                            savedFavouriteBrand,
                            savedFavouriteCategory,
                            recommendationContext,
                            productContext
                    ))
                    .user(message)
                    .call()
                    .content();

        } catch (Exception e) {
            log.error("Error while generating AI chat response:", e);
            throw new RuntimeException("Failed to generate content", e);
        }
    }
}
