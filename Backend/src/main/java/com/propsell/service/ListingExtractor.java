package com.propsell.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * "Quick fill from text": reads a pasted listing and pulls out price, size, type and area.
 * This is a rules based version of the frontend helper. Later you can replace the body with an LLM call
 * and keep the same method, so nothing else changes.
 */
@Component
public class ListingExtractor {

    private static final String[] AREAS = {
        "Colombo 07", "Colombo 03", "Colombo 05", "Nugegoda", "Kottawa", "Rajagiriya", "Malabe",
        "Battaramulla", "Maharagama", "Dehiwala", "Mount Lavinia", "Kaduwela", "Homagama",
        "Piliyandala", "Kandy", "Galle", "Negombo"
    };

    private static final int FLAGS = Pattern.CASE_INSENSITIVE;
    private static final Pattern COMMA_DIGITS = Pattern.compile("(\\d),(\\d)");
    private static final Pattern PRICE = Pattern.compile("(?:LKR|Rs\\.?)\\s*([\\d.]+)\\s*(m\\b|mn\\b|million)?", FLAGS);
    private static final Pattern PERCHES = Pattern.compile("([\\d.]+)\\s*(?:perch(?:es)?|p\\b)", FLAGS);
    private static final Pattern BEDS = Pattern.compile("(\\d+)\\s*(?:bed(?:room)?s?|br\\b)", FLAGS);
    private static final Pattern BATHS = Pattern.compile("(\\d+)\\s*bath(?:room)?s?", FLAGS);
    private static final Pattern SQFT = Pattern.compile("([\\d.]+)\\s*(?:sq\\.?\\s*ft|sqft|square\\s*feet)", FLAGS);
    private static final Pattern APARTMENT = Pattern.compile("\\b(apartment|flat|condo|condominium)\\b", FLAGS);
    private static final Pattern HOUSE = Pattern.compile("\\b(house|villa|bungalow|home)\\b", FLAGS);
    private static final Pattern LAND = Pattern.compile("\\b(land|plot|block)\\b", FLAGS);

    public record Extraction(Map<String, String> found, int count) {
    }

    public Extraction extract(String input) {
        String t = COMMA_DIGITS.matcher(input == null ? "" : input).replaceAll("$1$2");
        Map<String, String> found = new LinkedHashMap<>();

        Matcher price = PRICE.matcher(t);
        if (price.find()) {
            double n = parse(price.group(1));
            boolean hasUnit = price.group(2) != null;
            if (!hasUnit && n >= 100000) {
                n = n / 1e6;
            } else if (!hasUnit) {
                n = Double.NaN;
            }
            if (n > 0) {
                found.put("priceM", format(Math.round(n * 100) / 100.0));
            }
        }

        Matcher perches = PERCHES.matcher(t);
        boolean hasPerches = perches.find();
        if (hasPerches) {
            found.put("perches", perches.group(1));
        }
        Matcher beds = BEDS.matcher(t);
        if (beds.find()) {
            found.put("beds", beds.group(1));
        }
        Matcher baths = BATHS.matcher(t);
        if (baths.find()) {
            found.put("baths", baths.group(1));
        }
        Matcher sqft = SQFT.matcher(t);
        if (sqft.find()) {
            found.put("areaSqft", sqft.group(1));
        }

        if (APARTMENT.matcher(t).find()) {
            found.put("type", "apartment");
        } else if (HOUSE.matcher(t).find()) {
            found.put("type", "house");
        } else if (hasPerches || LAND.matcher(t).find()) {
            found.put("type", "land");
        }

        String lower = t.toLowerCase();
        for (String area : AREAS) {
            if (lower.contains(area.toLowerCase())) {
                found.put("location", area);
                break;
            }
        }
        return new Extraction(found, found.size());
    }

    private static double parse(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static String format(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
