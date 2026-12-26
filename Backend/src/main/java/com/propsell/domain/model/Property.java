package com.propsell.domain.model;

import java.time.Instant;

/**
 * A property listing. Plain Java record: no database or web annotations live in the domain.
 * priceM is the price in LKR millions (28.5 means "LKR 28.5M"), exactly like the frontend.
 */
public record Property(
        String id,
        PropertyType type,
        String title,
        String location,
        Double priceM,
        Integer beds,
        Integer baths,
        Double areaSqft,
        Double perches,
        Integer aiMatch,
        String description,
        String image,
        Instant createdAt) {

    public String priceLabel() {
        if (priceM == null || priceM <= 0) {
            return "LKR -";
        }
        return "LKR " + trim(priceM) + "M";
    }

    /** "12.5 perch" for land, "3 bedrooms, 2 bathrooms, 1,420 sq ft" otherwise. */
    public String sizeLabel() {
        if (type == PropertyType.LAND) {
            return trim(perches) + " perch";
        }
        return plural(beds, "bedroom") + ", " + plural(baths, "bathroom") + ", "
                + String.format(java.util.Locale.US, "%,d", Math.round(areaSqft == null ? 0 : areaSqft)) + " sq ft";
    }

    private static String plural(Integer n, String word) {
        int v = n == null ? 0 : n;
        return v + " " + word + (v == 1 ? "" : "s");
    }

    public static String trim(Double d) {
        if (d == null) {
            return "0";
        }
        if (d == Math.rint(d)) {
            return String.valueOf(d.longValue());
        }
        return String.valueOf(d);
    }
}
