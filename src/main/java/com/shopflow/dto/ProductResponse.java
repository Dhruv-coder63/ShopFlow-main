
package com.shopflow.dto;

import lombok.Data;

@Data
public class ProductResponse implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    private String description;
    private Double price;
    private Integer quantity;
    private String category;
    private String brand;
    private String image;
}
