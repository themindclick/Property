package com.propsell.web;

import com.propsell.domain.model.Property;
import com.propsell.domain.model.PropertyType;
import com.propsell.service.Copywriter;
import com.propsell.service.ListingExtractor;
import com.propsell.web.dto.Dtos.CopywriterRequest;
import com.propsell.web.dto.Dtos.ExtractRequest;
import com.propsell.web.dto.Dtos.ExtractResponse;
import java.time.Clock;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Generate copy" and "Quick fill from text" on the property screens. Replaces lib/copywriter.js and lib/extractListing.js. */
@RestController
@RequestMapping("/api/ai")
public class AiToolsController {

    private final Copywriter copywriter;
    private final ListingExtractor extractor;
    private final Clock clock;

    public AiToolsController(Copywriter copywriter, ListingExtractor extractor, Clock clock) {
        this.copywriter = copywriter;
        this.extractor = extractor;
        this.clock = clock;
    }

    @PostMapping("/copywriter")
    public Copywriter.Copy copy(@RequestBody CopywriterRequest r) {
        Property p = new Property("preview", PropertyType.fromValue(r.type()), r.title(), r.location(), r.priceM(),
                r.beds(), r.baths(), r.areaSqft(), r.perches(), null, "", null, clock.instant());
        return copywriter.generate(p, r.variant() == null ? 0 : r.variant());
    }

    @PostMapping("/extract-listing")
    public ExtractResponse extract(@RequestBody ExtractRequest r) {
        ListingExtractor.Extraction e = extractor.extract(r.text());
        return new ExtractResponse(e.found(), e.count());
    }
}
