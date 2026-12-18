package com.shopflow.service;

import com.shopflow.dto.ProductComboRequest;
import com.shopflow.dto.ProductComboResponse;
import com.shopflow.entity.Product;
import com.shopflow.repository.ProductRepository;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductComboServiceTest {

    @Test
    void selectsOnlyInStockProductsWhoseCombinedPriceFitsBudget() {
        Product first = product("aaaaaaaaaaaaaaaaaaaaaaaa", "Jacket", 1500, 4);
        Product second = product("bbbbbbbbbbbbbbbbbbbbbbbb", "Trousers", 1200, 3);
        Product third = product("cccccccccccccccccccccccc", "Shoes", 1500, 2);
        Product outOfStock = product("dddddddddddddddddddddddd", "Belt", 500, 0);
        Product individuallyOverBudget =
                product("eeeeeeeeeeeeeeeeeeeeeeee", "Coat", 3600, 2);

        ProductRepository productRepository = mock(ProductRepository.class);
        when(productRepository.findAll()).thenReturn(List.of(
                first, second, third, outOfStock, individuallyOverBudget
        ));

        UserPreferenceService preferences = mock(UserPreferenceService.class);
        when(preferences.getFavouriteBrand("shopper@example.com"))
                .thenReturn(Optional.empty());
        when(preferences.getFavouriteCategory("shopper@example.com"))
                .thenReturn(Optional.empty());

        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt()
                .system(anyString())
                .user(anyString())
                .call()
                .content())
                .thenReturn("""
                        aaaaaaaaaaaaaaaaaaaaaaaa
                        bbbbbbbbbbbbbbbbbbbbbbbb
                        cccccccccccccccccccccccc
                        dddddddddddddddddddddddd
                        eeeeeeeeeeeeeeeeeeeeeeee
                        """);

        ProductComboService service = new ProductComboService(
                builder,
                productRepository,
                preferences
        );

        ProductComboResponse response = service.selectCombo(
                "shopper@example.com",
                new ProductComboRequest("Office", 3500.0, "Classic")
        );

        assertEquals(List.of(first, second), response.products());
        assertEquals(2700.0, response.totalPrice());
    }

    private Product product(String id, String name, double price, int quantity) {
        return new Product(
                new ObjectId(id),
                name,
                "ShopFlow catalog item",
                price,
                quantity,
                "Clothing",
                "ShopFlow",
                null
        );
    }
}
