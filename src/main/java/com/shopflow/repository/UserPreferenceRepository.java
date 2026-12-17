
package com.shopflow.repository;

import com.shopflow.entity.UserPreference;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserPreferenceRepository
        extends MongoRepository<UserPreference, String> {

    Optional<UserPreference> findByUserEmail(String userEmail);
}
