package com.propsell.web;

import com.propsell.config.AiProperties;
import com.propsell.service.DashboardService;
import com.propsell.web.dto.Dtos.*;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** One call for everything the dashboard and the sidebar show. Replaces src/data/mock.js. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService service;
    private final Mapper mapper;
    private final AiProperties ai;

    public DashboardController(DashboardService service, Mapper mapper, AiProperties ai) {
        this.service = service;
        this.mapper = mapper;
        this.ai = ai;
    }

    @GetMapping
    public DashboardResponse get() {
        var o = service.overview();
        List<StatCardDto> stats = o.stats().stream()
                .map(s -> new StatCardDto(s.id(), s.label(), s.value(), s.note(), s.icon(), s.tone())).toList();
        return new DashboardResponse(
                mapper.user(),
                stats,
                new SalesActivityDto(
                        o.thisWeek().stream().map(d -> new DayPointDto(d.day(), d.total(), d.qualified())).toList(),
                        o.lastWeek().stream().map(d -> new DayPointDto(d.day(), d.total(), d.qualified())).toList()),
                o.priorityChats().stream().map(mapper::priority).toList(),
                new NavCountsDto(o.unreadChats(), o.upcomingVisits()),
                new AiEngineDto(true, ai.provider()));
    }
}
