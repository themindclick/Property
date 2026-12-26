package com.propsell.service;

import com.propsell.domain.error.NotFoundException;
import com.propsell.domain.error.ValidationException;
import com.propsell.domain.model.Property;
import com.propsell.domain.model.PropertyType;
import com.propsell.domain.port.PropertyRepository;
import java.time.Clock;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for the property inventory. Talks to storage only through PropertyRepository. */
@Service
@Transactional
public class PropertyService {

    private final PropertyRepository properties;
    private final Clock clock;

    public PropertyService(PropertyRepository properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Property> list() {
        return properties.findAll().stream()
                .sorted(Comparator.comparing(Property::createdAt).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public Property get(String id) {
        return properties.findById(id).orElseThrow(() -> new NotFoundException("Property", id));
    }

    public Property create(PropertyDraft draft) {
        PropertyType type = validate(draft);
        Property property = build(properties.nextId(), type, draft, null, clock.instant());
        return properties.save(property);
    }

    public Property update(String id, PropertyDraft draft) {
        Property existing = get(id);
        PropertyType type = validate(draft);
        return properties.save(build(id, type, draft, existing.aiMatch(), existing.createdAt()));
    }

    public void delete(String id) {
        get(id);
        properties.deleteById(id);
    }

    private static Property build(String id, PropertyType type, PropertyDraft d, Integer aiMatch,
                                  java.time.Instant createdAt) {
        boolean land = type == PropertyType.LAND;
        return new Property(
                id, type, d.title().trim(), d.location().trim(), d.priceM(),
                land ? null : d.beds(), land ? null : d.baths(), land ? null : d.areaSqft(),
                land ? d.perches() : null,
                aiMatch,
                d.description() == null ? "" : d.description().trim(),
                blankToNull(d.image()),
                createdAt);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    /** Same rules as the frontend upload form, so both sides agree. */
    static PropertyType validate(PropertyDraft d) {
        Map<String, String> errors = new LinkedHashMap<>();
        PropertyType type = null;
        try {
            type = PropertyType.fromValue(d.type());
        } catch (IllegalArgumentException e) {
            errors.put("type", e.getMessage());
        }
        if (d.title() == null || d.title().isBlank()) {
            errors.put("title", "Enter a property name.");
        }
        if (d.location() == null || d.location().isBlank()) {
            errors.put("location", "Enter the area or city.");
        }
        if (d.priceM() == null || !(d.priceM() > 0)) {
            errors.put("priceM", "Enter the asking price in LKR millions, for example 28.5.");
        }
        if (type == PropertyType.LAND) {
            if (d.perches() == null || !(d.perches() > 0)) {
                errors.put("perches", "Enter the land size in perches.");
            }
        } else if (type != null) {
            if (d.beds() == null || d.beds() < 0) {
                errors.put("beds", "Enter the number of bedrooms.");
            }
            if (d.baths() == null || d.baths() < 0) {
                errors.put("baths", "Enter the number of bathrooms.");
            }
            if (d.areaSqft() == null || !(d.areaSqft() > 0)) {
                errors.put("areaSqft", "Enter the floor area in sq ft.");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return type;
    }
}
