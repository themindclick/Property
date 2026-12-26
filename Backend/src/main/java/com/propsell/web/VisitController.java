package com.propsell.web;

import com.propsell.service.VisitService;
import com.propsell.web.dto.Dtos.VisitPatch;
import com.propsell.web.dto.Dtos.VisitRequest;
import com.propsell.web.dto.Dtos.VisitResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** The calendar. Replaces src/data/visits.js and VisitsContext. Dates are "YYYY-MM-DD", times "HH:mm". */
@RestController
@RequestMapping("/api/visits")
public class VisitController {

    private final VisitService service;
    private final Mapper mapper;

    public VisitController(VisitService service, Mapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    public List<VisitResponse> list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(from, to).stream().map(mapper::visit).toList();
    }

    @GetMapping("/time-slots")
    public List<String> slots() {
        return VisitService.TIME_SLOTS.stream().map(LocalTime::toString).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VisitResponse create(@RequestBody VisitRequest r) {
        return mapper.visit(service.create(new VisitService.VisitDraft(r.buyerId(), r.buyerName(), r.property(),
                date(r.date()), time(r.time()), r.status())));
    }

    @PatchMapping("/{id}")
    public VisitResponse update(@PathVariable String id, @RequestBody VisitPatch r) {
        return mapper.visit(service.update(id, date(r.date()), time(r.time()), r.status(), r.property()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    private static LocalDate date(String s) {
        return s == null || s.isBlank() ? null : LocalDate.parse(s);
    }

    private static LocalTime time(String s) {
        return s == null || s.isBlank() ? null : LocalTime.parse(s);
    }
}
