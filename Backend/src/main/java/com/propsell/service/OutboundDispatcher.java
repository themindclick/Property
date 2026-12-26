package com.propsell.service;

import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.port.MessagingGateway;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Picks the right MessagingGateway for a conversation's channel and sends the text.
 * This is the only place that knows "WhatsApp conversations go through the WhatsApp gateway".
 */
@Component
public class OutboundDispatcher {

    private static final Logger log = LoggerFactory.getLogger(OutboundDispatcher.class);

    private final Map<Channel, MessagingGateway> gateways = new EnumMap<>(Channel.class);

    public OutboundDispatcher(List<MessagingGateway> all) {
        for (MessagingGateway gateway : all) {
            if (gateways.put(gateway.channel(), gateway) != null) {
                throw new IllegalStateException("Two MessagingGateway beans for channel " + gateway.channel());
            }
        }
    }

    /** @return true if the channel accepted the message. Never throws, so one bad send cannot break a request. */
    public boolean dispatch(Conversation conversation, String text) {
        MessagingGateway gateway = gateways.get(conversation.getChannel());
        if (gateway == null) {
            log.warn("No gateway for channel {}; message not sent", conversation.getChannel());
            return false;
        }
        try {
            gateway.send(new MessagingGateway.OutboundMessage(conversation.getId(), conversation.getExternalId(), text));
            return true;
        } catch (RuntimeException e) {
            log.error("Sending to {} failed: {}", conversation.getChannel(), e.getMessage());
            return false;
        }
    }
}
