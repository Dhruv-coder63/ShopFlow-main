package com.shopflow.repository;

import com.shopflow.entity.Cart;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface CartRepository extends MongoRepository<Cart, ObjectId> {

    Optional<Cart> findByUserId(String userId);

}
