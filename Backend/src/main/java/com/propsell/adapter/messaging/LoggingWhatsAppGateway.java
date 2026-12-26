package com.propsell.adapter.messaging;

import com.propsell.domain.model.Channel;
import com.propsell.domain.port.MessagingGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Used while WhatsApp is not connected: prints what would have been sent. Lets you test the flow offline. */
@Component
@ConditionalOnProperty(name = "propsell.whatsapp.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingWhatsAppGateway implements MessagingGateway {

    private static final Logger log = LoggerFactory.getLogger(LoggingWhatsAppGateway.class);

    @Override
    public Channel channel() {
        return Channel.WHATSAPP;
    }

    @Override
    public void send(OutboundMessage message) {
        log.info("[WhatsApp OFF] would send to {}: {}", message.recipient(), message.text());
    }
}
