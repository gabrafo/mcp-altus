package dev.gabrafo.conversational_ai.repositories;

import dev.gabrafo.conversational_ai.model.entities.Conversation;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends MongoRepository<Conversation, String> {

    Optional<Conversation> findByUserId(UUID userId);
}
