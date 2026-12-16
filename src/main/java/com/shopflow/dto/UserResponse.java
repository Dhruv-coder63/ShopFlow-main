package com.shopflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import org.bson.types.ObjectId;

@Data
@AllArgsConstructor
public class UserResponse {
    private ObjectId id;
    private String name;
    private String email;

}
