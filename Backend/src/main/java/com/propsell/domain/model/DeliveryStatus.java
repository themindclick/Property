package com.propsell.domain.model;

import java.util.Locale;

public enum DeliveryStatus {
    SENT, READ, FAILED;

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }
}
