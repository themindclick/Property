package com.propsell.service;

/** What the upload form sends when creating or editing a listing. */
public record PropertyDraft(
        String type,
        String title,
        String location,
        Double priceM,
        Integer beds,
        Integer baths,
        Double areaSqft,
        Double perches,
        String description,
        String image) {
}
