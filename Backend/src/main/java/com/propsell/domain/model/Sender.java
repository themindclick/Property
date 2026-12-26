package com.propsell.domain.model;

import java.util.Locale;

/** Who wrote a message: the buyer, the AI agent, or a human sales agent. */
public enum Sender {
    BUYER, AI, AGENT;

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }
}
