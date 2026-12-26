package com.propsell.domain.model;

import java.util.Locale;

public enum VisitStatus {
    CONFIRMED, PENDING;

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static VisitStatus fromValue(String v) {
        return valueOf(v.trim().toUpperCase(Locale.ROOT));
    }
}
