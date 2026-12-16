package com.shopflow.repository;

import com.shopflow.entity.Order;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OrderRepository extends MongoRepository<Order,ObjectId> {
    List<Order> findByUserId(String userId);
}
