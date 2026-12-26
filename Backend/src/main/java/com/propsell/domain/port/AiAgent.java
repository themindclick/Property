package com.propsell.domain.port;

import com.propsell.domain.model.Conversation;
import com.propsell.domain.model.Property;
import java.util.List;

/**
 * PORT: the brain that writes replies to buyers.
 * Included implementations: a rules agent (works offline, no key) and an Anthropic (Claude) agent.
 * To use another model, write a class that implements this interface.
 */
public interface AiAgent {

    AgentReply reply(AgentRequest request);

    /**
     * @param conversation the whole conversation so far (the buyer message is already added)
     * @param inventory    the listings the agent is allowed to talk about
     */
    record AgentRequest(Conversation conversation, List<Property> inventory) {
        public String latestBuyerText() {
            var msgs = conversation.getMessages();
            for (int i = msgs.size() - 1; i >= 0; i--) {
                if (msgs.get(i).sender() == com.propsell.domain.model.Sender.BUYER) {
                    return msgs.get(i).text();
                }
            }
            return "";
        }
    }

    /** handoff = true means "a human should take over this chat". */
    record AgentReply(String text, boolean handoff) {
    }
}
