package com.propsell.adapter.ai;

import com.propsell.domain.model.Property;
import com.propsell.domain.port.AiAgent;
import com.propsell.service.LeadScorer;
import com.propsell.service.VisitService;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The default agent. No API key, no internet: it answers with simple rules.
 * It lets you test the whole WhatsApp flow today, and it is also the fallback when a real model is down.
 */
@Component
@ConditionalOnProperty(name = "propsell.ai.provider", havingValue = "rules", matchIfMissing = true)
public class RuleBasedAgent implements AiAgent {

    @Override
    public AgentReply reply(AgentRequest request) {
        String text = request.latestBuyerText();
        String t = text.toLowerCase(Locale.ROOT);
        List<Property> inventory = request.inventory();
        Property mentioned = LeadScorer.findMentioned(t, inventory);

        if (has(t, "human", "real person", "agent please", "call me", "speak to", "talk to someone")) {
            return new AgentReply("Of course. I am asking one of our sales agents to take over this chat. They will reply shortly.", true);
        }
        if (has(t, "visit", "viewing", "see the", "come and see", "saturday", "sunday", "tomorrow")) {
            String slots = VisitService.TIME_SLOTS.stream().map(Object::toString).collect(Collectors.joining(", "));
            String about = mentioned != null ? " for " + mentioned.title() : "";
            return new AgentReply("Happy to arrange a site visit" + about + ". Our daily slots are " + slots
                    + ". Which day and time suit you?", false);
        }
        if (has(t, "loan", "bank", "mortgage", "financ")) {
            return new AgentReply("Good question about financing. Our sales agent will explain the loan options with you personally and reply here soon.", true);
        }
        if (has(t, "price", "negotiable", "discount", "how much", "cost")) {
            if (mentioned != null) {
                return new AgentReply(mentioned.title() + " in " + mentioned.location() + " is listed at " + mentioned.priceLabel()
                        + ". I will check with the owner about flexibility. Would you like to visit first?", false);
            }
            return new AgentReply("Which property are you asking about? Tell me the area and I will share the price.", false);
        }
        if (mentioned != null) {
            return new AgentReply("Yes, " + describe(mentioned) + " Would you like to schedule a visit?", false);
        }
        if (has(t, "hi", "hello", "hey", "available", "details")) {
            return new AgentReply("Hello! I can help you find a property. What is your budget and which area do you prefer?", false);
        }
        return new AgentReply("Thanks for your message. Could you tell me your budget and preferred area so I can suggest the best listings?", false);
    }

    private static String describe(Property p) {
        return "the " + p.sizeLabel() + " " + p.type().value() + " in " + p.location() + " is available at " + p.priceLabel() + ".";
    }

    private static boolean has(String text, String... needles) {
        for (String n : needles) {
            if (n.length() <= 3 ? containsWord(text, n) : text.contains(n)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsWord(String text, String word) {
        return java.util.regex.Pattern.compile("\\b" + java.util.regex.Pattern.quote(word) + "\\b").matcher(text).find();
    }
}
