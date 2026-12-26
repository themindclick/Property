package com.propsell.adapter.messaging;

import com.propsell.domain.model.Channel;
import com.propsell.domain.port.MessagingGateway;
import org.springframework.stereotype.Component;

/**
 * Website chatbot channel. Nothing to push: the website widget gets replies in the HTTP response
 * and polls GET /api/public/chat/{sessionId}/messages for human replies.
 */
@Component
public class WebChatGateway implements MessagingGateway {

    @Override
    public Channel channel() {
        return Channel.WEB;
    }

    @Override
    public void send(OutboundMessage message) {
        // intentionally empty
    }
}
