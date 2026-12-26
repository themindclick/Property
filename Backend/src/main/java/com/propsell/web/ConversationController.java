package com.propsell.web;

import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.Property;
import com.propsell.service.ConversationService;
import com.propsell.service.PropertyService;
import com.propsell.web.dto.Dtos.AiToggleRequest;
import com.propsell.web.dto.Dtos.ConversationResponse;
import com.propsell.web.dto.Dtos.InboxSummaryResponse;
import com.propsell.web.dto.Dtos.TextRequest;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** The inbox. Replaces src/data/inbox.js and the state handling in InboxPage. */
@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversations;
    private final PropertyService properties;
    private final Mapper mapper;

    public ConversationController(ConversationService conversations, PropertyService properties, Mapper mapper) {
        this.conversations = conversations;
        this.properties = properties;
        this.mapper = mapper;
    }

    /** filter = all | unread | hot ; q = search text */
    @GetMapping
    public List<ConversationResponse> list(@RequestParam(defaultValue = "all") String filter,
                                           @RequestParam(required = false) String q) {
        Map<String, Property> index = index();
        return conversations.list(filter, q).stream().map(c -> mapper.conversation(c, index)).toList();
    }

    @GetMapping("/summary")
    public InboxSummaryResponse summary() {
        var s = conversations.summary();
        return new InboxSummaryResponse(s.waiting(), s.active(), s.hot());
    }

    @GetMapping("/{id}")
    public ConversationResponse get(@PathVariable String id) {
        return one(conversations.get(id));
    }

    /** Called when the agent opens a chat. */
    @PostMapping("/{id}/read")
    public ConversationResponse read(@PathVariable String id) {
        return one(conversations.markRead(id));
    }

    @PutMapping("/{id}/ai")
    public ConversationResponse toggleAi(@PathVariable String id, @RequestBody AiToggleRequest r) {
        return one(conversations.setAiActive(id, r.active()));
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse send(@PathVariable String id, @RequestBody TextRequest r) {
        return one(conversations.sendAgentMessage(id, r.text()));
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse note(@PathVariable String id, @RequestBody TextRequest r) {
        return one(conversations.addNote(id, r.text()));
    }

    @PostMapping("/{id}/voice-notes")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse voice(@PathVariable String id, @RequestBody TextRequest r) {
        return one(conversations.addVoiceNote(id, r.text()));
    }

    private ConversationResponse one(Conversation c) {
        return mapper.conversation(c, index());
    }

    private Map<String, Property> index() {
        return properties.list().stream().collect(Collectors.toMap(Property::id, Function.identity()));
    }
}
