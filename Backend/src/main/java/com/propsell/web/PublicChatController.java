package com.propsell.web;

import com.propsell.domain.error.NotFoundException;
import com.propsell.domain.error.ValidationException;
import com.propsell.domain.model.Channel;
import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.Sender;
import com.propsell.service.ChatService;
import com.propsell.service.ConversationService;
import com.propsell.web.dto.Dtos.WebChatMessage;
import com.propsell.web.dto.Dtos.WebChatRequest;
import com.propsell.web.dto.Dtos.WebChatResponse;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.*;

/**
 * The website chatbot. The widget on the client website calls this. It uses the SAME ChatService and AI agent
 * as WhatsApp, only the channel is WEB. These routes are public (no API key), so add rate limiting before launch.
 */
@RestController
@RequestMapping("/api/public/chat")
@CrossOrigin(origins = "*") // the widget lives on the client's own website; tighten to its domain in production
public class PublicChatController {

    private static final Pattern SESSION = Pattern.compile("[A-Za-z0-9_-]{8,100}");

    private final ChatService chat;
    private final ConversationService conversations;
    private final Mapper mapper;

    public PublicChatController(ChatService chat, ConversationService conversations, Mapper mapper) {
        this.chat = chat;
        this.conversations = conversations;
        this.mapper = mapper;
    }

    @PostMapping
    public WebChatResponse send(@RequestBody WebChatRequest r) {
        checkSession(r.sessionId());
        if (r.message() == null || r.message().isBlank() || r.message().length() > 2000) {
            throw new ValidationException("message", "Write a message (up to 2000 characters).");
        }
        var result = chat.handleInbound(new ChatService.InboundMessage(Channel.WEB, r.sessionId(), r.name(), null, r.message().trim()));
        boolean human = conversations.get(result.conversationId()).isAiActive() == false;
        return new WebChatResponse(result.conversationId(),
                result.replies().stream().map(m -> new WebChatMessage(m.sender().value(), m.text(), m.sentAt().toString())).toList(),
                human);
    }

    /** The widget polls this to show replies from a human agent. */
    @GetMapping("/{sessionId}/messages")
    public List<WebChatMessage> messages(@PathVariable String sessionId) {
        checkSession(sessionId);
        Conversation c = conversations.findByExternal(Channel.WEB, sessionId)
                .orElseThrow(() -> new NotFoundException("Chat", sessionId));
        return c.getMessages().stream()
                .map(m -> new WebChatMessage(m.sender() == Sender.BUYER ? "visitor" : m.sender().value(), m.text(), m.sentAt().toString()))
                .toList();
    }

    private static void checkSession(String id) {
        if (id == null || !SESSION.matcher(id).matches()) {
            throw new ValidationException("sessionId", "sessionId must be 8 to 100 letters, digits, _ or -.");
        }
    }
}
