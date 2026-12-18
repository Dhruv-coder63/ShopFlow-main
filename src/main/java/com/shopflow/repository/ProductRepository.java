package com.shopflow.repository;

import com.shopflow.entity.Product;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;


import java.util.List;

public interface ProductRepository extends MongoRepository<Product, ObjectId> {
    List<Product> findByCategory(String category);
    List<Product> findByBrandIgnoreCase(String brand);
    List<Product> findByNameContainingIgnoreCase(String name);
    @Query("{ '_id': ?0, 'quantity': { $gte: ?1 } }")
    @Update("{ '$inc': { 'quantity': ?2 } }")
    long deductStock(ObjectId productId, int requestedQuantity, int negativeQuantity);
}
