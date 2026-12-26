package com.propsell.web;

import com.propsell.service.PropertyDraft;
import com.propsell.service.PropertyService;
import com.propsell.web.dto.Dtos.PropertyRequest;
import com.propsell.web.dto.Dtos.PropertyResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Inventory page and the upload form. Replaces src/data/properties.js and PropertiesContext. */
@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private final PropertyService service;
    private final Mapper mapper;

    public PropertyController(PropertyService service, Mapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    public List<PropertyResponse> list() {
        return service.list().stream().map(mapper::property).toList();
    }

    @GetMapping("/{id}")
    public PropertyResponse get(@PathVariable String id) {
        return mapper.property(service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PropertyResponse create(@RequestBody PropertyRequest r) {
        return mapper.property(service.create(draft(r)));
    }

    @PutMapping("/{id}")
    public PropertyResponse update(@PathVariable String id, @RequestBody PropertyRequest r) {
        return mapper.property(service.update(id, draft(r)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    private static PropertyDraft draft(PropertyRequest r) {
        return new PropertyDraft(r.type(), r.title(), r.location(), r.priceM(), r.beds(), r.baths(), r.areaSqft(),
                r.perches(), r.description(), r.image());
    }
}
