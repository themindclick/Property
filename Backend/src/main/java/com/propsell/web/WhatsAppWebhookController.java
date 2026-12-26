package com.propsell.web;

import com.propsell.adapter.messaging.whatsapp.WhatsAppPayloadParser;
import com.propsell.adapter.messaging.whatsapp.WhatsAppSignatureVerifier;
import com.propsell.config.WhatsAppProperties;
import com.propsell.service.ChatService;
import com.propsell.service.InboundExecutor;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Meta calls these two URLs:
 *   GET  /webhooks/whatsapp  once, to verify you own the endpoint
 *   POST /webhooks/whatsapp  for every message a buyer sends
 * Flow: parse, check signature, hand each message to ChatService (in the background), answer 200 fast.
 */
@RestController
@RequestMapping("/webhooks/whatsapp")
public class WhatsAppWebhookController {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookController.class);

    private final WhatsAppProperties props;
    private final WhatsAppSignatureVerifier verifier;
    private final WhatsAppPayloadParser parser;
    private final ChatService chat;
    private final InboundExecutor executor;

    public WhatsAppWebhookController(WhatsAppProperties props, WhatsAppSignatureVerifier verifier,
                                     WhatsAppPayloadParser parser, ChatService chat, InboundExecutor executor) {
        this.props = props;
        this.verifier = verifier;
        this.parser = parser;
        this.chat = chat;
        this.executor = executor;
    }

    @GetMapping
    public ResponseEntity<String> verify(@RequestParam(name = "hub.mode", required = false) String mode,
                                         @RequestParam(name = "hub.verify_token", required = false) String token,
                                         @RequestParam(name = "hub.challenge", required = false) String challenge) {
        if ("subscribe".equals(mode) && !props.verifyToken().isBlank() && props.verifyToken().equals(token)) {
            return ResponseEntity.ok(challenge);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Verification failed");
    }

    @PostMapping
    public ResponseEntity<String> receive(@RequestBody String body,
                                          @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature) {
        if (!verifier.isValid(body, signature)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Bad signature");
        }
        List<ChatService.InboundMessage> messages;
        try {
            messages = parser.parse(body);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
        for (ChatService.InboundMessage message : messages) {
            executor.run(() -> {
                try {
                    chat.handleInbound(message);
                } catch (RuntimeException e) {
                    log.error("Could not process WhatsApp message {}: {}", message.externalMessageId(), e.toString());
                }
            });
        }
        return ResponseEntity.ok("EVENT_RECEIVED");
    }
}
