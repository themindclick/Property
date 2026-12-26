package com.propsell.domain.model;

/** A property that fits this buyer, with a 0 to 100 match score. */
public record ListingMatch(String propertyId, int match) {
}
