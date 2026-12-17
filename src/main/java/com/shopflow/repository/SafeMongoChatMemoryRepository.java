
package com.shopflow.repository;

import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class SafeMongoChatMemoryRepository
        implements ChatMemoryRepository {

    private static final String COLLECTION = "ai_chat_memory";

    private final MongoTemplate mongoTemplate;

    public SafeMongoChatMemoryRepository(
            MongoTemplate mongoTemplate
    ) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<String> findConversationIds() {

        return mongoTemplate.findAll(Document.class, COLLECTION)
                .stream()
                .map(doc -> doc.getString("conversationId"))
                .filter(id -> id != null)
                .distinct()
                .toList();
    }

    @Override
    public List<Message> findByConversationId(
            String conversationId
    ) {

        Query query = Query.query(
                Criteria.where("conversationId").is(conversationId)
        );

        query.with(
                org.springframework.data.domain.Sort
                        .by("timestamp")
                        .ascending()
        );

        List<Document> documents = mongoTemplate.find(
                query,
                Document.class,
                COLLECTION
        );

        List<Message> messages = new ArrayList<>();

        for (Document document : documents) {

            Document messageDoc = document.get("message", Document.class);

            if (messageDoc == null) {
                continue;
            }

            String content = messageDoc.getString("content");
            String type = messageDoc.getString("type");

            if (content == null || type == null) {
                continue;
            }

            switch (type) {
                case "USER" ->
                        messages.add(new UserMessage(content));

                case "ASSISTANT" ->
                        messages.add(new AssistantMessage(content));

                case "SYSTEM" ->
                        messages.add(new SystemMessage(content));

                default ->
                        throw new IllegalStateException(
                                "Unsupported chat message type: " + type
                        );
            }
        }

        return messages;
    }

    @Override
    public void saveAll(
            String conversationId,
            List<Message> messages
    ) {

        deleteByConversationId(conversationId);

        Instant now = Instant.now();

        for (int i = 0; i < messages.size(); i++) {

            Message message = messages.get(i);

            Document messageDoc = new Document()
                    .append("content", message.getText())
                    .append("type", message.getMessageType().name())
                    .append("metadata", new Document()
                            .append(
                                    "messageType",
                                    message.getMessageType().name()
                            )
                    );

            Document conversationDoc = new Document()
                    .append("conversationId", conversationId)
                    .append("message", messageDoc)
                    .append(
                            "timestamp",
                            Date.from(now.plusMillis(i))
                    )
                    .append(
                            "_class",
                            "org.springframework.ai.chat.memory.repository.mongo.Conversation"
                    );

            mongoTemplate.insert(
                    conversationDoc,
                    COLLECTION
            );
        }
    }

    @Override
    public void deleteByConversationId(String conversationId) {

        Query query = Query.query(
                Criteria.where("conversationId").is(conversationId)
        );

        mongoTemplate.remove(query, COLLECTION);
    }
}
