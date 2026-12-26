package com.propsell.domain.model;

import java.util.Locale;

public enum ActivityType {
    AI, VISIT, HANDOFF, NOTE, VOICE;

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }
}
