
package com.shopflow.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class MongoIndexConfig {

    @Bean
    public ApplicationRunner createIndexes(MongoTemplate mongoTemplate) {

        return args -> {

            // Unique index for User Email
            mongoTemplate.indexOps("users")
                    .createIndex(
                            new Index()
                                    .on("email", Sort.Direction.ASC)
                                    .unique()
                                    .named("email")
                    );

            // Unique index for Cart User ID
            mongoTemplate.indexOps("carts")
                    .createIndex(
                            new Index()
                                    .on("userId", Sort.Direction.ASC)
                                    .unique()
                                    .named("userId")
                    );

            // Index for Order User ID
            mongoTemplate.indexOps("orders")
                    .createIndex(
                            new Index()
                                    .on("userId", Sort.Direction.ASC)
                                    .named("userId")
                    );
        };
    }
}
