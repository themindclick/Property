package com.propsell.domain.model;

import java.util.Locale;

/** The three kinds of listing the frontend knows about. JSON uses the lowercase value. */
public enum PropertyType {
    LAND, APARTMENT, HOUSE;

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static PropertyType fromValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Property type is required.");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown property type: " + value);
        }
    }

    public String label() {
        return switch (this) {
            case LAND -> "Land";
            case APARTMENT -> "Apartment";
            case HOUSE -> "House";
        };
    }
}
