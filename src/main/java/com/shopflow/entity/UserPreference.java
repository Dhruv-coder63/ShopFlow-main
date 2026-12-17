
package com.shopflow.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Document(collection = "user_preferences")
public class UserPreference {

    @Id
    private String id;

    private String userEmail;
    private String favouriteBrand;
    private String favouriteCategory;
    private Instant updatedAt;

    public UserPreference() {
    }

    public UserPreference(String userEmail, String favouriteBrand) {
        this.userEmail = userEmail;
        this.favouriteBrand = favouriteBrand;
        this.updatedAt = Instant.now();
    }
}
