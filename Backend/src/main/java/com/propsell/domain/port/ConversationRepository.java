package com.propsell.domain.port;

import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import java.util.List;
import java.util.Optional;

/** PORT: how the app stores conversations (with their messages and activity). */
public interface ConversationRepository {
    List<Conversation> findAll();

    Optional<Conversation> findById(String id);

    Optional<Conversation> findByChannelAndExternalId(Channel channel, String externalId);

    Conversation save(Conversation conversation);

    /** Used to ignore a WhatsApp message that Meta delivers twice. */
    boolean existsMessageWithExternalId(String externalMessageId);
}
