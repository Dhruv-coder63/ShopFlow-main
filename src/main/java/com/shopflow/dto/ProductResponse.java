
package com.shopflow.dto;

import lombok.Data;

@Data
public class ProductResponse {

    private String id;
    private String name;
    private String description;
    private Double price;
    private Integer quantity;
    private String category;
    private String brand;
    private String image;
}
