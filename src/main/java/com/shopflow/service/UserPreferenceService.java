
package com.shopflow.service;

import com.shopflow.entity.UserPreference;
import com.shopflow.repository.UserPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserPreferenceService {

    private final UserPreferenceRepository preferenceRepository;

    public void saveFavouriteBrand(String userEmail, String brand) {

        UserPreference preference = preferenceRepository
                .findByUserEmail(userEmail)
                .orElseGet(() -> {
                    UserPreference newPreference = new UserPreference();
                    newPreference.setUserEmail(userEmail);
                    return newPreference;
                });

        preference.setFavouriteBrand(brand);
        preference.setUpdatedAt(Instant.now());

        preferenceRepository.save(preference);
    }

    public Optional<String> getFavouriteBrand(String userEmail) {

        return preferenceRepository.findByUserEmail(userEmail)
                .map(UserPreference::getFavouriteBrand);
    }

    // Save favourite category
    public void saveFavouriteCategory(String userEmail, String category) {

        UserPreference preference = preferenceRepository
                .findByUserEmail(userEmail)
                .orElseGet(() -> {
                    UserPreference newPreference = new UserPreference();
                    newPreference.setUserEmail(userEmail);
                    return newPreference;
                });

        preference.setFavouriteCategory(category);
        preference.setUpdatedAt(Instant.now());

        preferenceRepository.save(preference);
    }

    // Get favourite category
    public Optional<String> getFavouriteCategory(String userEmail) {

        return preferenceRepository.findByUserEmail(userEmail)
                .map(UserPreference::getFavouriteCategory);
    }
}
