package com.propsell.domain.model;

import java.util.Locale;

public enum Urgency {
    HOT, WARM, COLD;

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Urgency fromValue(String v) {
        return valueOf(v.trim().toUpperCase(Locale.ROOT));
    }
}
