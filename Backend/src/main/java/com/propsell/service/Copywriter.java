package com.propsell.service;

import com.propsell.domain.model.Property;
import com.propsell.domain.model.PropertyType;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Writes Facebook and SEO text in English and Sinhala for a listing. Template based, like the frontend.
 * Replace the body with an LLM call later; the result shape ({en:{facebook,seo}, si:{facebook,seo}}) stays.
 */
@Component
public class Copywriter {

    public record Copy(Texts en, Texts si) {
    }

    public record Texts(String facebook, String seo) {
    }

    private record Ctx(String title, String loc, String price, String size, String sizeSi) {
    }

    private interface Template {
        String apply(Ctx c);
    }

    private static final List<Template> EN_HOUSE = List.of(
            c -> "Find your next chapter at " + c.title + "—premium living in " + c.loc + ", now from " + c.price + ". " + c.size + ". Book your private viewing today.",
            c -> c.title + " is waiting for you in " + c.loc + ". " + c.size + ", from " + c.price + ". Message us to arrange a private viewing.");
    private static final List<Template> EN_APARTMENT = List.of(
            c -> "Elevate your lifestyle at " + c.title + "—apartment living in " + c.loc + ", from " + c.price + ". " + c.size + ". Book your private viewing today.",
            c -> "Your new address in " + c.loc + ": " + c.title + ". " + c.size + ", from " + c.price + ". Message us to arrange a viewing.");
    private static final List<Template> EN_LAND = List.of(
            c -> "Secure your piece of " + c.loc + "—" + c.title + ", " + c.size + ", from " + c.price + ". Message us to arrange a site visit today.",
            c -> "Looking to build in " + c.loc + "? " + c.title + " offers " + c.size + " from " + c.price + ". Contact us for a site visit.");

    private static final List<Template> SI_HOUSE = List.of(
            c -> c.loc + " හි ඔබේ සිහින නිවස — " + c.title + ". " + c.price + " සිට. " + c.sizeSi + ". අදම පෞද්ගලික නැරඹීමක් වෙන්කරවා ගන්න.",
            c -> c.title + " — " + c.loc + " හි ඔබ බලා සිටි නිවස. " + c.sizeSi + ", " + c.price + " සිට. නැරඹීමට අප අමතන්න.");
    private static final List<Template> SI_APARTMENT = List.of(
            c -> c.loc + " හි සුවපහසු අපාර්ට්මන්ට් එකක් — " + c.title + ". " + c.price + " සිට. " + c.sizeSi + ". අදම නැරඹීමක් වෙන්කරවා ගන්න.",
            c -> c.title + " — " + c.loc + " හි නවීන අපාර්ට්මන්ට් එකක්. " + c.sizeSi + ", " + c.price + " සිට. වැඩි විස්තර සඳහා අපට පණිවිඩයක් එවන්න.");
    private static final List<Template> SI_LAND = List.of(
            c -> c.loc + " හි ඉඩමක් — " + c.title + ", " + c.sizeSi + ". " + c.price + " සිට. අදම අපට පණිවිඩයක් එවා නැරඹීමක් වෙන්කරවා ගන්න.",
            c -> c.loc + " හි ඔබේ ඉඩම සොයමින් සිටිනවාද? " + c.title + " — " + c.sizeSi + ", " + c.price + " සිට. නැරඹීමට අප අමතන්න.");

    public Copy generate(Property p, int variant) {
        int v = Math.floorMod(variant, 2);
        boolean land = p.type() == PropertyType.LAND;
        String size = p.sizeLabel();
        String sizeSi = land
                ? "පර්චස් " + Property.trim(p.perches())
                : "නිදන කාමර " + p.beds() + "ක්, නාන කාමර " + p.baths() + "ක්";
        Ctx c = new Ctx(p.title(), p.location(), p.priceLabel(), size, sizeSi);

        String siType = switch (p.type()) {
            case LAND -> "ඉඩමක්";
            case HOUSE -> "නිවසක්";
            case APARTMENT -> "අපාර්ට්මන්ට් එකක්";
        };

        String enFacebook = pick(p.type(), EN_HOUSE, EN_APARTMENT, EN_LAND).get(v).apply(c);
        String siFacebook = pick(p.type(), SI_HOUSE, SI_APARTMENT, SI_LAND).get(v).apply(c);
        String enSeo = p.title() + " | " + p.type().label() + " for sale in " + p.location() + "\n"
                + p.title() + " is a " + p.type().value() + " for sale in " + p.location() + ", Sri Lanka. " + size
                + ". Priced from " + p.priceLabel() + ". Contact us to arrange a viewing.";
        String siSeo = p.title() + " | " + p.location() + " හි විකිණීමට ඇති " + siType + "\n"
                + p.location() + ", ශ්‍රී ලංකාවේ විකිණීමට ඇති " + siType + " — " + p.title() + ". " + sizeSi
                + ". මිල " + p.priceLabel() + " සිට. නැරඹීමක් සඳහා අප අමතන්න.";
        return new Copy(new Texts(enFacebook, enSeo), new Texts(siFacebook, siSeo));
    }

    private static List<Template> pick(PropertyType type, List<Template> house, List<Template> apartment, List<Template> land) {
        return switch (type) {
            case HOUSE -> house;
            case APARTMENT -> apartment;
            case LAND -> land;
        };
    }
}
