package com.propsell.adapter.persistence.jpa;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ConversationJpa extends JpaRepository<ConversationEntity, String> {
    Optional<ConversationEntity> findByChannelAndExternalId(String channel, String externalId);

    @Query("select count(m) from ConversationEntity c join c.messages m where m.externalId = :externalId")
    long countMessagesByExternalId(@Param("externalId") String externalId);
}
