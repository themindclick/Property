package com.propsell.web;

import com.propsell.domain.model.Channel;
import com.propsell.service.ChatService;
import com.propsell.web.dto.Dtos.SimulateWhatsAppRequest;
import com.propsell.web.dto.Dtos.WebChatMessage;
import com.propsell.web.dto.Dtos.WebChatResponse;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Pretend a buyer sent a WhatsApp message, without Meta. Great for learning. Off when propsell.dev.enabled=false. */
@RestController
@RequestMapping("/api/dev")
@ConditionalOnProperty(name = "propsell.dev.enabled", havingValue = "true")
public class DevController {

    private final ChatService chat;

    public DevController(ChatService chat) {
        this.chat = chat;
    }

    @PostMapping("/whatsapp/simulate")
    public WebChatResponse simulate(@RequestBody SimulateWhatsAppRequest r) {
        String from = r.from() == null ? "" : r.from().replaceAll("[^0-9]", "");
        if (from.isEmpty()) {
            throw new com.propsell.domain.error.ValidationException("from", "from must be a phone number such as 94771234567.");
        }
        var result = chat.handleInbound(new ChatService.InboundMessage(Channel.WHATSAPP, from, r.name(),
                "sim-" + UUID.randomUUID(), r.text()));
        return new WebChatResponse(result.conversationId(),
                result.replies().stream().map(m -> new WebChatMessage(m.sender().value(), m.text(), m.sentAt().toString())).toList(),
                false);
    }
}
