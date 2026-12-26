package com.propsell.domain.port;

import com.propsell.domain.model.Channel;

/**
 * PORT: sends a message out to a buyer on one channel.
 * To connect another service (Twilio, Telegram, SMS) write a class that implements this and
 * returns its channel. Nothing else in the app has to change.
 */
public interface MessagingGateway {

    Channel channel();

    /** Send the text. Throw an exception if the channel rejected it. */
    void send(OutboundMessage message);

    record OutboundMessage(String conversationId, String recipient, String text) {
    }
}
